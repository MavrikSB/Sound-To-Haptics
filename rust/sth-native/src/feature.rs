use crate::dsp::{bit_reverse_table, fft};

pub const RATE: u32 = 22050;
pub const HOP: usize = 220;
pub const BANDS: usize = 64;
pub const CHANNELS: usize = 2;
pub const WIDTH: usize = BANDS * CHANNELS;

const LONG: usize = 2048;
const SHORT: usize = 512;
const LOWEST_HZ: f64 = 21.5;
const HIGHEST_HZ: f64 = 10500.0;
const RANGE_DB: f32 = 80.0;
const HEADROOM_DB: f32 = 10.0;
const SILENCE: f32 = 1e-4;
const DC_CUTOFF_HZ: f64 = 18.0;

pub fn frame_count(samples: usize) -> usize {
    samples / HOP + 1
}

pub fn rms_track(x: &[f32]) -> Vec<f32> {
    let half = HOP as i64;
    (0..frame_count(x.len()) as i64)
        .map(|k| {
            let from = (k * half - half).max(0) as usize;
            let to = ((k * half + half) as usize).min(x.len());
            let sum: f64 = x[from.min(to)..to].iter().map(|v| (*v as f64) * (*v as f64)).sum();
            (sum / (2 * HOP) as f64).sqrt() as f32
        })
        .collect()
}

pub fn reference(mix: &[f32]) -> f32 {
    let mut track = rms_track(mix);
    let at = ((track.len() - 1) as f64 * 0.95).round() as usize;
    let (_, value, _) = track.select_nth_unstable_by(at, |a, b| a.total_cmp(b));
    value.max(SILENCE)
}

pub fn without_dc(x: &[f32]) -> Vec<f32> {
    let keep = (-2.0 * std::f64::consts::PI * DC_CUTOFF_HZ / RATE as f64).exp();
    let mut last = x.first().copied().unwrap_or(0.0) as f64;
    let mut y = 0f64;
    x.iter()
        .map(|v| {
            let now = *v as f64;
            y = keep * (y + now - last);
            last = now;
            y as f32
        })
        .collect()
}

fn hann(n: usize) -> Vec<f32> {
    (0..n).map(|i| (0.5 - 0.5 * (2.0 * std::f64::consts::PI * i as f64 / n as f64).cos()) as f32).collect()
}

fn centres() -> Vec<f64> {
    let bin = RATE as f64 / LONG as f64;
    let build = |ratio: f64| {
        let mut f = LOWEST_HZ;
        (0..BANDS + 2)
            .map(|_| {
                let now = f;
                f += bin.max(f * ratio);
                now
            })
            .collect::<Vec<f64>>()
    };
    let (mut lo, mut hi) = (0.01, 0.5);
    for _ in 0..60 {
        let mid = 0.5 * (lo + hi);
        if build(mid)[BANDS + 1] > HIGHEST_HZ {
            hi = mid;
        } else {
            lo = mid;
        }
    }
    build(lo)
}

fn filterbank() -> Vec<(usize, Vec<f32>)> {
    let bin = RATE as f64 / LONG as f64;
    centres()
        .windows(3)
        .map(|w| {
            let first = (w[0] / bin).floor() as usize + 1;
            let last = ((w[2] / bin).ceil() as usize).min(LONG / 2);
            let weights = (first..last.max(first + 1))
                .map(|b| {
                    let f = b as f64 * bin;
                    let up = (f - w[0]) / (w[1] - w[0]);
                    let down = (w[2] - f) / (w[2] - w[1]);
                    up.min(down).max(0.0) as f32
                })
                .collect();
            (first, weights)
        })
        .collect()
}

fn scaled(power: f32) -> f32 {
    ((10.0 * (power + 1e-12).log10() + RANGE_DB - HEADROOM_DB) / RANGE_DB).clamp(0.0, 1.0)
}

pub fn log_mel_with(x: &[f32], reference: f32) -> (usize, Vec<f32>) {
    let frames = frame_count(x.len());
    let gain = 1.0 / reference.max(SILENCE);
    let (long, short) = (hann(LONG), hann(SHORT));
    let long_norm = gain * std::f32::consts::SQRT_2 / long.iter().sum::<f32>();
    let short_norm = gain * std::f32::consts::SQRT_2 / short.iter().sum::<f32>();
    let bank = filterbank();
    let rev = bit_reverse_table(LONG);
    let angle = |i: usize| -2.0 * std::f64::consts::PI * i as f64 / LONG as f64;
    let cos: Vec<f32> = (0..LONG / 2).map(|i| angle(i).cos() as f32).collect();
    let sin: Vec<f32> = (0..LONG / 2).map(|i| angle(i).sin() as f32).collect();
    let mut out = vec![0f32; frames * WIDTH];
    let workers = std::thread::available_parallelism().map(|v| v.get()).unwrap_or(4).clamp(1, 8);
    let chunk = frames.div_ceil(workers);
    std::thread::scope(|scope| {
        for (part, rows) in out.chunks_mut(chunk * WIDTH).enumerate() {
            let (long, short, bank, rev, cos, sin) = (&long, &short, &bank, &rev, &cos, &sin);
            scope.spawn(move || {
                let mut re = vec![0f32; LONG];
                let mut im = vec![0f32; LONG];
                let mut slow = vec![0f32; LONG / 2 + 1];
                let mut fast = vec![0f32; LONG / 2 + 1];
                let pad = (LONG - SHORT) / 2;
                for (i, row) in rows.chunks_mut(WIDTH).enumerate() {
                    let start = ((part * chunk + i) * HOP) as i64 - (LONG / 2) as i64;
                    for k in 0..LONG {
                        let at = start + k as i64;
                        let v = if at >= 0 { x.get(at as usize).copied().unwrap_or(0.0) } else { 0.0 };
                        re[k] = v * long[k] * long_norm;
                        im[k] = if (pad..pad + SHORT).contains(&k) { v * short[k - pad] * short_norm } else { 0.0 };
                    }
                    fft(&mut re, &mut im, false, cos, sin, rev);
                    for b in 0..=LONG / 2 {
                        let m = (LONG - b) % LONG;
                        let (ar, ai) = (re[b] + re[m], im[b] - im[m]);
                        let (br, bi) = (im[b] + im[m], re[m] - re[b]);
                        slow[b] = 0.25 * (ar * ar + ai * ai);
                        fast[b] = 0.25 * (br * br + bi * bi);
                    }
                    let (a, b) = row.split_at_mut(BANDS);
                    for (band, (first, weights)) in bank.iter().enumerate() {
                        let sum = |p: &[f32]| weights.iter().zip(&p[*first..]).map(|(w, v)| w * v).sum::<f32>();
                        a[band] = scaled(sum(&slow));
                        b[band] = scaled(sum(&fast));
                    }
                }
            });
        }
    });
    (frames, out)
}

pub fn log_mel(x: &[f32]) -> (usize, Vec<f32>) {
    let x = without_dc(x);
    log_mel_with(&x, reference(&x))
}

pub fn log_mel_stems(stems: &[&[f32]; 4]) -> (usize, Vec<f32>) {
    let stems: Vec<Vec<f32>> = stems.iter().map(|s| without_dc(s)).collect();
    let n = stems.iter().map(|s| s.len()).max().unwrap_or(0);
    let mix: Vec<f32> = (0..n).map(|i| stems.iter().map(|s| s.get(i).copied().unwrap_or(0.0)).sum()).collect();
    let level = reference(&mix);
    let frames = frame_count(n);
    let mut out = vec![0f32; frames * WIDTH * 4];
    for (s, stem) in stems.iter().enumerate() {
        let (_, one) = log_mel_with(stem, level);
        for (dst, src) in out.chunks_mut(WIDTH * 4).zip(one.chunks(WIDTH)) {
            dst[s * WIDTH..(s + 1) * WIDTH].copy_from_slice(src);
        }
    }
    (frames, out)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn tone(n: usize, hz: f32, amp: f32) -> Vec<f32> {
        (0..n).map(|i| amp * (2.0 * std::f32::consts::PI * hz * i as f32 / RATE as f32).sin()).collect()
    }

    fn loudest(row: &[f32]) -> usize {
        (0..row.len()).max_by(|a, b| row[*a].total_cmp(&row[*b])).unwrap()
    }

    #[test]
    fn shape_and_range() {
        let (frames, mel) = log_mel(&tone(22050, 440.0, 0.3));
        assert_eq!(frames, 101);
        assert_eq!(mel.len(), frames * WIDTH);
        assert!(mel.iter().all(|v| (0.0..=1.0).contains(v)));
        let (frames, mel) = log_mel(&[]);
        assert_eq!((frames, mel.len()), (1, WIDTH));
    }

    #[test]
    fn every_band_hears_its_own_tone() {
        let c = centres();
        assert!(c[BANDS] < HIGHEST_HZ && c[BANDS] > 0.85 * HIGHEST_HZ);
        for band in [1, 4, 10, 30, 50, 63] {
            let (_, mel) = log_mel(&tone(22050, c[band + 1] as f32, 0.3));
            let row = &mel[50 * WIDTH..51 * WIDTH];
            assert!(loudest(&row[..BANDS]).abs_diff(band) <= 1, "band {band}");
        }
    }

    #[test]
    fn loudness_does_not_matter() {
        let x: Vec<f32> = tone(44100, 110.0, 0.5).iter().zip(tone(44100, 3000.0, 0.1)).map(|(a, b)| a + b).collect();
        let quiet: Vec<f32> = x.iter().map(|v| v * 0.05).collect();
        for (a, b) in log_mel(&x).1.iter().zip(log_mel(&quiet).1) {
            assert!((a - b).abs() < 2e-3);
        }
    }

    #[test]
    fn a_click_peaks_on_its_own_frame() {
        let mut x = vec![0f32; 22050];
        x[60 * HOP] = 1.0;
        let (_, mel) = log_mel_with(&without_dc(&x), 0.05);
        let energy: Vec<f32> = mel.chunks(WIDTH).map(|r| r[BANDS..].iter().sum()).collect();
        assert_eq!(loudest(&energy), 60);
    }

    #[test]
    fn a_constant_offset_does_not_matter() {
        let mut beat: Vec<f32> = tone(66150, 55.0, 0.1).iter().zip(tone(66150, 900.0, 0.04)).map(|(a, b)| a + b).collect();
        for hit in 0..6 {
            for (k, v) in tone(4000, 90.0, 0.5).iter().enumerate() {
                beat[hit * 11025 + k] += v * (-(k as f32) / 900.0).exp();
            }
        }
        let shifted: Vec<f32> = beat.iter().map(|v| v + 0.05).collect();
        let worst = |a: &[f32], b: &[f32]| a.iter().zip(b).map(|(x, y)| (x - y).abs()).fold(0.0, f32::max);
        assert!(worst(&log_mel(&beat).1, &log_mel(&shifted).1) < 5e-3);
        assert!(worst(&log_mel_with(&beat, 0.2).1, &log_mel_with(&shifted, 0.2).1) > 0.2);
        let quiet = tone(66150, 300.0, 0.05);
        let quiet_shifted: Vec<f32> = quiet.iter().map(|v| v - 0.05).collect();
        let plain = log_mel_stems(&[&beat, &quiet, &quiet, &quiet]).1;
        let moved = log_mel_stems(&[&shifted, &quiet_shifted, &quiet, &shifted[..0]]).1;
        for (a, b) in plain.chunks(4 * WIDTH).zip(moved.chunks(4 * WIDTH)) {
            assert!(worst(&a[..2 * WIDTH], &b[..2 * WIDTH]) < 2e-2);
        }
    }

    #[test]
    fn dc_removal_leaves_the_kick_range_alone() {
        let x = tone(22050, 45.0, 0.5);
        let y = without_dc(&x);
        let level = |v: &[f32]| (v[11025..].iter().map(|s| s * s).sum::<f32>() / 11025.0).sqrt();
        assert!((20.0 * (level(&y) / level(&x)).log10()).abs() < 1.0);
    }

    #[test]
    fn stems_share_the_reference_of_their_sum() {
        let (a, b) = (tone(22050, 80.0, 0.4), tone(22050, 2000.0, 0.02));
        let zero = vec![0f32; 22050];
        let (frames, all) = log_mel_stems(&[&a, &zero, &b, &zero]);
        assert_eq!(all.len(), frames * WIDTH * 4);
        let row = &all[50 * WIDTH * 4..51 * WIDTH * 4];
        let top = |s: usize| row[s * WIDTH..s * WIDTH + BANDS].iter().cloned().fold(0.0, f32::max);
        assert!(top(0) > top(2) + 0.2);
        assert_eq!(top(1), 0.0);
    }

    #[test]
    fn four_minutes_are_fast() {
        let x: Vec<f32> = (0..240 * RATE as usize).map(|i| ((i * 7919 % 1009) as f32 - 504.0) / 2000.0).collect();
        let t = std::time::Instant::now();
        log_mel(&x);
        assert!(t.elapsed().as_secs_f32() < 3.0, "{:?}", t.elapsed());
        eprintln!("{:?}", t.elapsed());
    }
}
