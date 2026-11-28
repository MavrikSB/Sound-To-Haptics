pub struct Layout {
    pub n: usize,
    pub hop: usize,
    pub t: usize,
    pub f: usize,
}

impl Layout {
    pub fn bins(&self) -> usize {
        self.n / 2 + 1
    }

    fn valid(&self, frames: usize, span: usize, window: &[f32], cos: &[f32], sin: &[f32]) -> bool {
        self.n >= 2
            && self.n.is_power_of_two()
            && self.hop > 0
            && self.f <= self.bins()
            && frames >= 1
            && frames <= self.t
            && window.len() == self.n
            && cos.len() == self.n / 2
            && sin.len() == self.n / 2
            && (frames - 1) * self.hop + self.n <= span
    }
}

pub fn bit_reverse_table(n: usize) -> Vec<usize> {
    let bits = n.trailing_zeros();
    (0..n).map(|i| ((i as u32).reverse_bits() >> (32 - bits)) as usize).collect()
}

pub fn fft(re: &mut [f32], im: &mut [f32], inverse: bool, cos: &[f32], sin: &[f32], rev: &[usize]) {
    let size = re.len();
    for i in 0..size {
        let j = rev[i];
        if j > i {
            re.swap(i, j);
            im.swap(i, j);
        }
    }
    let sign = if inverse { -1f32 } else { 1f32 };
    let mut len = 2;
    while len <= size {
        let half = len / 2;
        let step = size / len;
        let mut start = 0;
        while start < size {
            let mut k = 0;
            for j in start..start + half {
                let wr = cos[k];
                let wi = sign * sin[k];
                let l = j + half;
                let xr = re[l] * wr - im[l] * wi;
                let xi = re[l] * wi + im[l] * wr;
                re[l] = re[j] - xr;
                im[l] = im[j] - xi;
                re[j] += xr;
                im[j] += xi;
                k += step;
            }
            start += len;
        }
        len *= 2;
    }
    if inverse {
        let s = 1f32 / size as f32;
        for v in re.iter_mut() {
            *v *= s;
        }
        for v in im.iter_mut() {
            *v *= s;
        }
    }
}

fn worker_count(items: usize) -> usize {
    let cores = std::thread::available_parallelism().map(|n| n.get()).unwrap_or(4);
    cores.clamp(1, 8).min(items.max(1))
}

fn par_each<T: Send, W: Fn(T, &mut [f32], &mut [f32]) + Sync>(mut items: Vec<T>, scratch: usize, work: W) {
    if items.is_empty() {
        return;
    }
    let workers = worker_count(items.len());
    let chunk = items.len().div_ceil(workers);
    let work = &work;
    std::thread::scope(|scope| {
        while !items.is_empty() {
            let rest = items.split_off(chunk.min(items.len()));
            let mine = std::mem::replace(&mut items, rest);
            scope.spawn(move || {
                let mut re = vec![0f32; scratch];
                let mut im = vec![0f32; scratch];
                for item in mine {
                    work(item, &mut re, &mut im);
                }
            });
        }
    });
}

#[allow(clippy::too_many_arguments)]
pub fn stft(
    layout: &Layout,
    x: &[f32],
    frames: usize,
    window: &[f32],
    cos: &[f32],
    sin: &[f32],
    spec_re: &mut [f32],
    spec_im: &mut [f32],
    mag: &mut [f32],
) -> bool {
    let (n, t, f, bins) = (layout.n, layout.t, layout.f, layout.bins());
    let span = x.len() / 2;
    if !layout.valid(frames, span, window, cos, sin)
        || spec_re.len() < 2 * t * bins
        || spec_im.len() < 2 * t * bins
        || mag.len() < 2 * t * f
    {
        return false;
    }
    let rev = bit_reverse_table(n);
    let items: Vec<_> = spec_re[..2 * t * bins]
        .chunks_mut(bins)
        .zip(spec_im[..2 * t * bins].chunks_mut(bins))
        .zip(mag[..2 * t * f].chunks_mut(f.max(1)))
        .enumerate()
        .filter_map(|(row, ((re_row, im_row), mag_row))| {
            let (c, i) = (row / t, row % t);
            (i < frames).then_some((c, i, re_row, im_row, mag_row))
        })
        .collect();
    par_each(items, n, |(c, i, re_row, im_row, mag_row), re, im| {
        let o = c * span + i * layout.hop;
        for k in 0..n {
            re[k] = x[o + k] * window[k];
            im[k] = 0f32;
        }
        fft(re, im, false, cos, sin, &rev);
        re_row.copy_from_slice(&re[..bins]);
        im_row.copy_from_slice(&im[..bins]);
        for b in 0..f {
            mag_row[b] = (re[b] * re[b] + im[b] * im[b]).sqrt();
        }
    });
    true
}

#[allow(clippy::too_many_arguments)]
pub fn istft(
    layout: &Layout,
    spec_re: &[f32],
    spec_im: &[f32],
    est: &[f32],
    stems: usize,
    frames: usize,
    window: &[f32],
    cos: &[f32],
    sin: &[f32],
    acc: &mut [f32],
) -> bool {
    let (n, hop, t, f, bins) = (layout.n, layout.hop, layout.t, layout.f, layout.bins());
    if stems == 0 || acc.len() % (stems * 2) != 0 {
        return false;
    }
    let span = acc.len() / (stems * 2);
    if !layout.valid(frames, span, window, cos, sin)
        || spec_re.len() < 2 * t * bins
        || spec_im.len() < 2 * t * bins
        || est.len() < stems * 2 * t * f
    {
        return false;
    }
    let rev = bit_reverse_table(n);
    let stem_stride = 2 * t * f;
    let mut scratch = vec![0f32; frames * stems * n];
    for c in 0..2 {
        let items: Vec<_> = scratch.chunks_mut(stems * n).enumerate().collect();
        par_each(items, n, |(i, out), re, im| {
            let m = c * t * f + i * f;
            let mut masks = vec![0f32; stems * f];
            let mut means = vec![0f32; stems];
            for b in 0..f {
                let mut denom = 1e-10f32;
                for s in 0..stems {
                    let e = est[s * stem_stride + m + b];
                    denom += e * e;
                }
                for s in 0..stems {
                    let e = est[s * stem_stride + m + b];
                    let v = (e * e + 1e-10f32 / stems as f32) / denom;
                    masks[s * f + b] = v;
                    means[s] += v;
                }
            }
            for mean in means.iter_mut() {
                *mean /= f as f32;
            }
            let row = c * t * bins + i * bins;
            for s in 0..stems {
                for b in 0..bins {
                    let g = if b < f { masks[s * f + b] } else { means[s] };
                    re[b] = spec_re[row + b] * g;
                    im[b] = spec_im[row + b] * g;
                }
                for b in bins..n {
                    re[b] = re[n - b];
                    im[b] = -im[n - b];
                }
                fft(re, im, true, cos, sin, &rev);
                let dst = &mut out[s * n..(s + 1) * n];
                for k in 0..n {
                    dst[k] = re[k] * window[k];
                }
            }
        });
        for s in 0..stems {
            let base = s * 2 * span + c * span;
            for i in 0..frames {
                let o = base + i * hop;
                let src = &scratch[(i * stems + s) * n..(i * stems + s + 1) * n];
                for (target, value) in acc[o..o + n].iter_mut().zip(src) {
                    *target += *value;
                }
            }
        }
    }
    true
}

#[cfg(test)]
mod tests {
    use super::*;

    fn tables(n: usize) -> (Vec<f32>, Vec<f32>, Vec<f32>) {
        let window = (0..n).map(|i| (0.5 - 0.5 * (2.0 * std::f64::consts::PI * i as f64 / n as f64).cos()) as f32).collect();
        let cos = (0..n / 2).map(|i| (-2.0 * std::f64::consts::PI * i as f64 / n as f64).cos() as f32).collect();
        let sin = (0..n / 2).map(|i| (-2.0 * std::f64::consts::PI * i as f64 / n as f64).sin() as f32).collect();
        (window, cos, sin)
    }

    #[test]
    fn fft_round_trips() {
        let n = 64;
        let (_, cos, sin) = tables(n);
        let rev = bit_reverse_table(n);
        let source: Vec<f32> = (0..n).map(|i| ((i * 37 % 11) as f32 - 5.0) / 7.0).collect();
        let mut re = source.clone();
        let mut im = vec![0f32; n];
        fft(&mut re, &mut im, false, &cos, &sin, &rev);
        fft(&mut re, &mut im, true, &cos, &sin, &rev);
        for (a, b) in re.iter().zip(&source) {
            assert!((a - b).abs() < 1e-5);
        }
    }

    #[test]
    fn single_stem_mask_reconstructs_signal() {
        let layout = Layout { n: 64, hop: 16, t: 8, f: 32 };
        let (window, cos, sin) = tables(layout.n);
        let span = (layout.t - 1) * layout.hop + layout.n;
        let bins = layout.bins();
        let x: Vec<f32> = (0..2 * span).map(|i| ((i * 7919 % 97) as f32 - 48.0) / 64.0).collect();
        let mut re = vec![0f32; 2 * layout.t * bins];
        let mut im = vec![0f32; 2 * layout.t * bins];
        let mut mag = vec![0f32; 2 * layout.t * layout.f];
        assert!(stft(&layout, &x, layout.t, &window, &cos, &sin, &mut re, &mut im, &mut mag));
        let est = mag.clone();
        let mut acc = vec![0f32; 2 * span];
        assert!(istft(&layout, &re, &im, &est, 1, layout.t, &window, &cos, &sin, &mut acc));
        let mut wsum = vec![0f32; span];
        for i in 0..layout.t {
            for k in 0..layout.n {
                wsum[i * layout.hop + k] += window[k] * window[k];
            }
        }
        for c in 0..2 {
            for p in layout.n..span - layout.n {
                let rebuilt = acc[c * span + p] / wsum[p];
                assert!((rebuilt - x[c * span + p]).abs() < 1e-3, "c={c} p={p}");
            }
        }
    }

    #[test]
    fn rejects_bad_layouts() {
        let layout = Layout { n: 48, hop: 16, t: 4, f: 8 };
        let (window, cos, sin) = tables(48);
        let mut out = vec![0f32; 1024];
        let (mut a, mut b) = (vec![0f32; 1024], vec![0f32; 1024]);
        assert!(!stft(&layout, &[0f32; 512], 2, &window, &cos, &sin, &mut a, &mut b, &mut out));
    }
}
