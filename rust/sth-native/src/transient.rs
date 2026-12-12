use crate::dsp::{bit_reverse_table, fft};
use crate::model;

pub const FORMAT_VERSION: u16 = 1;
pub const ALGO_VERSION: u16 = 7;
pub const SOURCE_DEVICE: u8 = 0;
pub const SOURCE_PC: u8 = 1;

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
#[repr(u8)]
pub enum Kind {
    Kick = 0,
    Snare = 1,
    Hat = 2,
    Other = 3,
    Vocal = 4,
}

#[derive(Clone, Debug)]
pub struct Event {
    pub t_ms: u32,
    pub kind: Kind,
    pub strength: f32,
    pub sharpness: f32,
}

#[derive(Clone, Debug)]
pub struct Texture {
    pub layer: u8,
    pub points: Vec<(u32, f32, f32)>,
}

#[derive(Clone, Debug)]
pub struct Timeline {
    pub duration_ms: u32,
    pub source: u8,
    pub events: Vec<Event>,
    pub textures: Vec<Texture>,
}

pub const LAYER_BASS: u8 = 0;
pub const LAYER_MELODY: u8 = 1;

pub struct Sources<'a> {
    pub drums: &'a [f32],
    pub bass: &'a [f32],
    pub melody: &'a [f32],
    pub other: &'a [f32],
    pub separated: bool,
}

struct Spectro {
    hop: usize,
    frames: usize,
    bands: usize,
    centers: Vec<f32>,
    logmag: Vec<f32>,
    power: Vec<f32>,
}

const BANDS_PER_OCTAVE: f32 = 12.0;
const LOG_LAMBDA: f32 = 100.0;
const MIN_ODF_SCALE: f32 = 0.15;
const PEAK_DELTA: f32 = 0.28;
const PEAK_FLOOR: f32 = 0.12;
const LOW_EDGE: f32 = 110.0;
const MID_EDGE: f32 = 2000.0;
const HIGH_EDGE: f32 = 7000.0;

fn fft_size(sr: u32) -> usize {
    if sr <= 24_000 { 1024 } else { 2048 }
}

fn hop_size(sr: u32) -> usize {
    if sr <= 24_000 { 128 } else { 256 }
}

fn filterbank(n: usize, sr: u32) -> (Vec<Vec<(usize, f32)>>, Vec<f32>) {
    let bins = n / 2 + 1;
    let bin_hz = sr as f32 / n as f32;
    let top = (sr as f32 / 2.0 - 100.0).min(16_000.0);
    let mut centers = Vec::new();
    let mut f = 30.0f32;
    while f < top {
        centers.push(f);
        f *= 2f32.powf(1.0 / BANDS_PER_OCTAVE);
    }
    let mut bank: Vec<Vec<(usize, f32)>> = Vec::new();
    let mut kept = Vec::new();
    let mut last_peak = usize::MAX;
    for i in 0..centers.len() {
        let c = centers[i];
        let lo = if i == 0 { c / 2f32.powf(1.0 / BANDS_PER_OCTAVE) } else { centers[i - 1] };
        let hi = if i + 1 < centers.len() { centers[i + 1] } else { c * 2f32.powf(1.0 / BANDS_PER_OCTAVE) };
        let mut weights = Vec::new();
        for b in 1..bins {
            let fb = b as f32 * bin_hz;
            let w = if fb > lo && fb <= c { (fb - lo) / (c - lo) } else if fb > c && fb < hi { (hi - fb) / (hi - c) } else { 0.0 };
            if w > 0.0 {
                weights.push((b, w));
            }
        }
        if weights.is_empty() {
            let b = ((c / bin_hz).round() as usize).clamp(1, bins - 1);
            weights.push((b, 1.0));
        }
        let peak = weights.iter().cloned().fold((0usize, -1f32), |acc, x| if x.1 > acc.1 { x } else { acc }).0;
        if peak == last_peak {
            continue;
        }
        last_peak = peak;
        bank.push(weights);
        kept.push(c);
    }
    (bank, kept)
}

fn spectrogram(x: &[f32], sr: u32, gain: f32) -> Spectro {
    let n = fft_size(sr);
    let hop = hop_size(sr);
    let frames = if x.len() > 0 { x.len() / hop + 1 } else { 0 };
    let (bank, centers) = filterbank(n, sr);
    let bands = bank.len();
    let window: Vec<f32> = (0..n).map(|i| 0.5 - 0.5 * (2.0 * std::f32::consts::PI * i as f32 / n as f32).cos()).collect();
    let cos: Vec<f32> = (0..n / 2).map(|k| (2.0 * std::f32::consts::PI * k as f32 / n as f32).cos()).collect();
    let sin: Vec<f32> = (0..n / 2).map(|k| (2.0 * std::f32::consts::PI * k as f32 / n as f32).sin()).collect();
    let rev = bit_reverse_table(n);
    let mut logmag = vec![0f32; frames * bands];
    let mut power = vec![0f32; frames * bands];
    let workers = std::thread::available_parallelism().map(|v| v.get()).unwrap_or(4).clamp(1, 8);
    let chunk = frames.div_ceil(workers).max(1);
    std::thread::scope(|scope| {
        for (ci, (lm, pw)) in logmag.chunks_mut(chunk * bands).zip(power.chunks_mut(chunk * bands)).enumerate() {
            let (window, cos, sin, rev, bank) = (&window, &cos, &sin, &rev, &bank);
            scope.spawn(move || {
                let mut re = vec![0f32; n];
                let mut im = vec![0f32; n];
                let mut mag = vec![0f32; n / 2 + 1];
                let first = ci * chunk;
                for local in 0..lm.len() / bands {
                    let t = first + local;
                    let start = (t * hop) as isize - (n / 2) as isize;
                    for i in 0..n {
                        let s = start + i as isize;
                        re[i] = if s >= 0 && (s as usize) < x.len() { x[s as usize] * gain * window[i] } else { 0.0 };
                        im[i] = 0.0;
                    }
                    fft(&mut re, &mut im, false, cos, sin, rev);
                    for b in 0..=n / 2 {
                        mag[b] = (re[b] * re[b] + im[b] * im[b]).sqrt() * (2.0 / n as f32);
                    }
                    for (k, weights) in bank.iter().enumerate() {
                        let mut p = 0f32;
                        for &(b, w) in weights {
                            p += mag[b] * mag[b] * w;
                        }
                        lm[local * bands + k] = (1.0 + LOG_LAMBDA * p.sqrt()).ln();
                        pw[local * bands + k] = p;
                    }
                }
            });
        }
    });
    Spectro { hop, frames, bands, centers, logmag, power }
}

fn percussive(s: &mut Spectro, frame_ms: f32) -> Vec<f32> {
    let (bands, frames) = (s.bands, s.frames);
    if frames < 8 || bands < 3 {
        return Vec::new();
    }
    let time_w = ((200.0 / frame_ms).round() as usize) | 1;
    let freq_w = 17usize.min(bands) | 1;
    let mut harmonic = vec![0f32; frames * bands];
    let workers = std::thread::available_parallelism().map(|v| v.get()).unwrap_or(4).clamp(1, 8);
    let per = bands.div_ceil(workers).max(1);
    let power = &s.power;
    let columns: Vec<Vec<f32>> = std::thread::scope(|scope| {
        let jobs: Vec<_> = (0..bands)
            .step_by(per)
            .map(|first| {
                scope.spawn(move || {
                    (first..(first + per).min(bands))
                        .map(|b| median_filter(&(0..frames).map(|t| power[t * bands + b]).collect::<Vec<f32>>(), time_w))
                        .collect::<Vec<Vec<f32>>>()
                })
            })
            .collect();
        jobs.into_iter().flat_map(|j| j.join().unwrap()).collect()
    });
    for (b, col) in columns.iter().enumerate() {
        for t in 0..frames {
            harmonic[t * bands + b] = col[t];
        }
    }
    for t in 0..frames {
        let row = &mut s.power[t * bands..(t + 1) * bands];
        let across = median_filter(row, freq_w);
        for b in 0..bands {
            let (p, h) = (across[b], harmonic[t * bands + b]);
            let mask = p * p / (p * p + h * h + 1e-24);
            harmonic[t * bands + b] = row[b] * (1.0 - mask);
            row[b] *= mask;
            s.logmag[t * bands + b] = (1.0 + LOG_LAMBDA * row[b].sqrt()).ln();
        }
    }
    harmonic
}

fn tempo_beats(o: &[f32], frame_ms: f32) -> Vec<f32> {
    let n = o.len();
    let mean = o.iter().sum::<f32>() / n.max(1) as f32;
    let sd = (o.iter().map(|v| (v - mean) * (v - mean)).sum::<f32>() / n.max(1) as f32).sqrt();
    if n < 64 || sd < 1e-9 {
        return Vec::new();
    }
    let z: Vec<f32> = o.iter().map(|v| (v - mean) / sd).collect();
    let lag = |ms: f32| (ms / frame_ms).round() as usize;
    let (min_lag, max_lag, prior) = (lag(60_000.0 / 190.0), lag(60_000.0 / 60.0), 500.0 / frame_ms);
    if max_lag + 8 >= n {
        return Vec::new();
    }
    let mut best = (min_lag, f32::MIN);
    for l in min_lag..=max_lag {
        let mut acc = 0f32;
        for t in l..n {
            acc += z[t] * z[t - l];
        }
        let weight = (-0.5 * ((l as f32 / prior).log2() / 0.9).powi(2)).exp();
        let score = acc / (n - l) as f32 * weight;
        if score > best.1 {
            best = (l, score);
        }
    }
    let period = best.0 as f32;
    let (lo, hi) = ((period * 0.5).round().max(1.0) as usize, (period * 2.0).round() as usize);
    let mut score = vec![0f32; n];
    let mut back = vec![usize::MAX; n];
    for t in 0..n {
        let mut top = 0f32;
        let mut from = usize::MAX;
        for tau in lo..=hi.min(t) {
            let penalty = 100.0 * ((tau as f32 / period).ln()).powi(2);
            let v = score[t - tau] - penalty;
            if from == usize::MAX || v > top {
                top = v;
                from = t - tau;
            }
        }
        score[t] = z[t].max(0.0) + if from == usize::MAX { 0.0 } else { top.max(0.0) };
        back[t] = if from != usize::MAX && top > 0.0 { from } else { usize::MAX };
    }
    let tail = n.saturating_sub(best.0.max(1))..n;
    let mut t = tail.clone().max_by(|&a, &b| score[a].partial_cmp(&score[b]).unwrap()).unwrap_or(n - 1);
    let mut beats = vec![t as f32 * frame_ms];
    while back[t] != usize::MAX {
        t = back[t];
        beats.push(t as f32 * frame_ms);
    }
    beats.reverse();
    beats
}

fn bar_positions(beats: &[f32], frame_ms: f32, low: &[f32], nb: usize, kick: &[f32]) -> Vec<u8> {
    let n = beats.len();
    let frames = kick.len();
    let mut pos: Vec<u8> = (0..n).map(|i| (i % 4) as u8).collect();
    if n < 8 || nb == 0 || frames == 0 || low.len() < frames * nb {
        return pos;
    }
    let frame = |ms: f32| ((ms / frame_ms).round().max(0.0) as usize).min(frames - 1);
    let spectra: Vec<Vec<f32>> = (0..n)
        .map(|i| {
            let a = frame(beats[i]);
            let next = if i + 1 < n { beats[i + 1] } else { 2.0 * beats[i] - beats[i - 1] };
            let b = frame(next).max(a + 1).min(frames);
            let mut v = vec![1e-9f32; nb];
            for t in a..b {
                for (k, x) in v.iter_mut().enumerate() {
                    *x += low[t * nb + k];
                }
            }
            let sum: f32 = v.iter().sum();
            v.iter_mut().for_each(|x| *x /= sum);
            v
        })
        .collect();
    let js = |p: &[f32], q: &[f32]| -> f32 {
        p.iter()
            .zip(q)
            .map(|(&x, &y)| {
                let m = 0.5 * (x + y);
                0.5 * x * (x / m).ln() + 0.5 * y * (y / m).ln()
            })
            .sum()
    };
    let change: Vec<f32> = (0..n).map(|i| if i == 0 { 0.0 } else { js(&spectra[i - 1], &spectra[i]) }).collect();
    let hit: Vec<f32> = (0..n)
        .map(|i| {
            let f = frame(beats[i]);
            kick[f.saturating_sub(2)..(f + 3).min(frames)].iter().cloned().fold(0f32, f32::max)
        })
        .collect();
    let norm = |v: &[f32]| {
        let m = (v.iter().sum::<f32>() / v.len() as f32).max(1e-9);
        v.iter().map(|x| x / m).collect::<Vec<f32>>()
    };
    let (change, hit) = (norm(&change), norm(&hit));
    let score: Vec<f32> = (0..n).map(|i| change[i] + 0.5 * hit[i]).collect();
    let windows = n.div_ceil(BEATS_PER_WINDOW);
    let table: Vec<[f32; 4]> = (0..windows)
        .map(|w| {
            let mut sum = [0f32; 4];
            let mut count = [0f32; 4];
            for i in w * BEATS_PER_WINDOW..((w + 1) * BEATS_PER_WINDOW).min(n) {
                sum[i % 4] += score[i];
                count[i % 4] += 1.0;
            }
            std::array::from_fn(|p| if count[p] > 0.0 { sum[p] / count[p] } else { 0.0 })
        })
        .collect();
    let flat: Vec<f32> = table.iter().flatten().cloned().collect();
    let penalty = 2.0 * percentile(&flat, 0.5);
    let mut best = table[0];
    let mut back = vec![[0usize; 4]; windows];
    for w in 1..windows {
        let mut next = [0f32; 4];
        for p in 0..4 {
            let (from, v) = (0..4)
                .map(|q| (q, best[q] - if q == p { 0.0 } else { penalty }))
                .fold((0, f32::MIN), |a, b| if b.1 > a.1 { b } else { a });
            next[p] = v + table[w][p];
            back[w][p] = from;
        }
        best = next;
    }
    let mut phase = (0..4).fold(0, |a, p| if best[p] > best[a] { p } else { a });
    let mut phases = vec![0usize; windows];
    for w in (0..windows).rev() {
        phases[w] = phase;
        phase = back[w][phase];
    }
    for (i, p) in pos.iter_mut().enumerate() {
        *p = ((i + 4 - phases[i / BEATS_PER_WINDOW]) % 4) as u8;
    }
    pos
}

fn metric(beats: &[f32], pos: &[u8], t: f32, kind: Kind) -> (f32, Option<(usize, usize)>) {
    let i = beats.partition_point(|&b| b <= t);
    if i == 0 || i >= beats.len() {
        return (0.75, None);
    }
    let (a, span) = (beats[i - 1], beats[i] - beats[i - 1]);
    if span <= 0.0 {
        return (0.75, None);
    }
    let phase = t - a;
    let near = |x: f32| (phase - x).abs() <= GRID_TOLERANCE_MS;
    if near(0.0) || near(span) {
        let k = if phase <= span * 0.5 { i - 1 } else { i };
        let w = match pos[k] {
            0 => 1.0,
            2 => 0.85,
            _ if kind == Kind::Snare => 0.9,
            _ => 0.75,
        };
        return (w, Some((k, 0)));
    }
    if near(span * 0.5) {
        return (0.55, Some((i - 1, 2)));
    }
    if near(span * 0.25) {
        return (0.4, Some((i - 1, 1)));
    }
    if near(span * 0.75) {
        return (0.4, Some((i - 1, 3)));
    }
    if near(span / 3.0) || near(span * 2.0 / 3.0) {
        return (0.4, None);
    }
    (0.3, None)
}

struct Sections {
    centers: Vec<f32>,
    gains: Vec<f32>,
}

impl Sections {
    fn gain_at(&self, t: f32) -> f32 {
        let c = &self.centers;
        if c.is_empty() {
            return 1.0;
        }
        let i = c.partition_point(|&x| x <= t);
        if i == 0 {
            return self.gains[0];
        }
        if i >= c.len() {
            return self.gains[c.len() - 1];
        }
        let f = (t - c[i - 1]) / (c[i] - c[i - 1]).max(1.0);
        self.gains[i - 1] + (self.gains[i] - self.gains[i - 1]) * f
    }
}

fn sections(src: &Sources, sr: u32, beats: &[f32], pos: &[u8]) -> Sections {
    let total_ms = src.drums.len() as f32 * 1000.0 / sr.max(1) as f32;
    let mut starts: Vec<f32> = beats.iter().zip(pos).filter(|(_, &p)| p == 0).map(|(&b, _)| b).collect();
    if starts.len() < 4 {
        starts = (0..).map(|k| k as f32 * 2000.0).take_while(|&t| t < total_ms).collect();
    }
    if starts.is_empty() {
        return Sections { centers: Vec::new(), gains: Vec::new() };
    }
    let end = |b: usize| if b + 1 < starts.len() { starts[b + 1] } else { total_ms };
    let at = |ms: f32| ((ms / 1000.0 * sr as f32).max(0.0) as usize).min(src.drums.len());
    let raw: Vec<f32> = (0..starts.len())
        .map(|b| {
            let (a, z) = (at(starts[b]), at(end(b)));
            let mut e = 0f64;
            for i in a..z {
                let d = src.drums[i] as f64;
                e += d * d;
                if src.separated {
                    let v = src.bass.get(i).copied().unwrap_or(0.0) as f64;
                    e += v * v;
                }
            }
            10.0 * ((e / (z - a).max(1) as f64) as f32 + 1e-12).log10()
        })
        .collect();
    let floor = percentile(&raw, 0.9) - 40.0;
    let energy: Vec<f32> = raw.iter().map(|&e| e.max(floor)).collect();
    let smooth: Vec<f32> = (0..energy.len())
        .map(|b| {
            let (a, z) = (b.saturating_sub(1), (b + 3).min(energy.len()));
            energy[a..z].iter().sum::<f32>() / (z - a) as f32
        })
        .collect();
    let (p10, p90) = (percentile(&smooth, 0.1), percentile(&smooth, 0.9));
    let gains = smooth
        .iter()
        .map(|&e| if p90 - p10 < 1.0 { 1.0 } else { SECTION_FLOOR + (1.0 - SECTION_FLOOR) * ((e - p10) / (p90 - p10)).clamp(0.0, 1.0) })
        .collect();
    let centers = (0..starts.len()).map(|b| 0.5 * (starts[b] + end(b))).collect();
    Sections { centers, gains }
}

fn percentile(values: &[f32], q: f32) -> f32 {
    if values.is_empty() {
        return 0.0;
    }
    let mut v: Vec<f32> = values.iter().cloned().filter(|x| x.is_finite()).collect();
    if v.is_empty() {
        return 0.0;
    }
    let k = ((v.len() - 1) as f32 * q.clamp(0.0, 1.0)).round() as usize;
    v.select_nth_unstable_by(k, |a, b| a.partial_cmp(b).unwrap());
    v[k]
}

fn group_range(centers: &[f32], lo: f32, hi: f32) -> std::ops::Range<usize> {
    let a = centers.iter().position(|&c| c >= lo).unwrap_or(centers.len());
    let b = centers.iter().position(|&c| c >= hi).unwrap_or(centers.len());
    a..b.max(a)
}

struct Flux {
    groups: [Vec<f32>; 4],
    power: [Vec<f32>; 4],
    spread: Vec<f32>,
}

const FLOOR_DB: f32 = -38.0;
const GATE_REACH: usize = 12;

fn superflux(s: &Spectro, lag: usize) -> Flux {
    let ranges = [
        group_range(&s.centers, 0.0, LOW_EDGE),
        group_range(&s.centers, LOW_EDGE, MID_EDGE),
        group_range(&s.centers, MID_EDGE, HIGH_EDGE),
        group_range(&s.centers, HIGH_EDGE, f32::MAX),
    ];
    let mut groups: [Vec<f32>; 4] = Default::default();
    let mut power: [Vec<f32>; 4] = Default::default();
    for g in 0..4 {
        groups[g] = vec![0f32; s.frames];
        power[g] = vec![0f32; s.frames];
    }
    let floor = 10f32.powf(FLOOR_DB / 10.0);
    let mut spread = vec![0f32; s.frames];
    let mut local = vec![0f32; s.bands];
    for t in 0..s.frames {
        let pw = &s.power[t * s.bands..(t + 1) * s.bands];
        for (gi, r) in ranges.iter().enumerate() {
            power[gi][t] = r.clone().map(|b| pw[b]).sum();
        }
        if t < lag {
            continue;
        }
        let cur = &s.logmag[t * s.bands..(t + 1) * s.bands];
        let prev = &s.logmag[(t - lag) * s.bands..(t - lag + 1) * s.bands];
        for b in 0..s.bands {
            let a = b.saturating_sub(GATE_REACH);
            let z = (b + GATE_REACH).min(s.bands - 1);
            local[b] = pw[a..=z].iter().cloned().fold(0f32, f32::max) * floor;
        }
        let mut rising = 0usize;
        for (gi, r) in ranges.iter().enumerate() {
            let mut sum = 0f32;
            for b in r.clone() {
                if pw[b] < local[b] {
                    continue;
                }
                let lo = b.saturating_sub(1);
                let hi = (b + 1).min(s.bands - 1);
                let mut m = prev[lo];
                for k in lo + 1..=hi {
                    m = m.max(prev[k]);
                }
                let d = cur[b] - m;
                if d > 0.0 {
                    sum += d;
                    if d > 0.1 {
                        rising += 1;
                    }
                }
            }
            groups[gi][t] = sum / r.len().max(1) as f32;
        }
        spread[t] = rising as f32 / s.bands.max(1) as f32;
    }
    Flux { groups, power, spread }
}

struct Biquad {
    b0: f32,
    b1: f32,
    b2: f32,
    a1: f32,
    a2: f32,
}

impl Biquad {
    fn new(sr: u32, freq: f32, highpass: bool) -> Biquad {
        let w0 = 2.0 * std::f32::consts::PI * (freq / sr as f32).min(0.49);
        let alpha = w0.sin() / (2.0 * std::f32::consts::FRAC_1_SQRT_2);
        let c = w0.cos();
        let a0 = 1.0 + alpha;
        let (b0, b1, b2) = if highpass { ((1.0 + c) / 2.0, -(1.0 + c), (1.0 + c) / 2.0) } else { ((1.0 - c) / 2.0, 1.0 - c, (1.0 - c) / 2.0) };
        Biquad { b0: b0 / a0, b1: b1 / a0, b2: b2 / a0, a1: -2.0 * c / a0, a2: (1.0 - alpha) / a0 }
    }

    fn run(&self, x: &[f32]) -> Vec<f32> {
        let mut y = vec![0f32; x.len()];
        let (mut x1, mut x2, mut y1, mut y2) = (0f32, 0f32, 0f32, 0f32);
        for i in 0..x.len() {
            let v = self.b0 * x[i] + self.b1 * x1 + self.b2 * x2 - self.a1 * y1 - self.a2 * y2;
            x2 = x1;
            x1 = x[i];
            y2 = y1;
            y1 = v;
            y[i] = v;
        }
        y
    }
}

fn envelope_ms(x: &[f32], sr: u32, gain: f32) -> Vec<f32> {
    let at = |i: usize| (i as u64 * sr as u64 / 1000) as usize;
    let n = (x.len() as u64 * 1000 / sr.max(1) as u64) as usize;
    let mut out = vec![0f32; n];
    for (i, o) in out.iter_mut().enumerate() {
        let (a, b) = (at(i), at(i + 1).min(x.len()));
        let mut e = 0f32;
        for v in &x[a..b.max(a)] {
            e += v * v;
        }
        *o = (e / (b - a).max(1) as f32).sqrt() * gain;
    }
    let mut smooth = out.clone();
    for i in 1..n.saturating_sub(1) {
        smooth[i] = (out[i - 1] + out[i] + out[i + 1]) / 3.0;
    }
    smooth
}

fn filtered(x: &[f32], sr: u32, freq: f32, highpass: bool) -> Vec<f32> {
    let q = Biquad::new(sr, freq, highpass);
    q.run(&q.run(x))
}

fn refine(env: &[f32], approx_ms: i64) -> i64 {
    if env.is_empty() {
        return approx_ms.max(0);
    }
    let lo = (approx_ms - 45).clamp(0, env.len() as i64 - 1) as usize;
    let hi = (approx_ms + 25).clamp(0, env.len() as i64 - 1) as usize;
    if hi <= lo + 2 {
        return approx_ms.max(0);
    }
    let mut peak_i = lo;
    for i in lo..=hi {
        if env[i] > env[peak_i] {
            peak_i = i;
        }
    }
    let mut base = env[peak_i];
    for i in lo..=peak_i {
        base = base.min(env[i]);
    }
    let rise = env[peak_i] - base;
    if rise <= 1e-6 {
        return approx_ms.max(0);
    }
    let target = base + 0.3 * rise;
    let mut i = peak_i;
    while i > lo && env[i - 1] >= target {
        i -= 1;
    }
    i as i64
}

fn rms(x: &[f32]) -> f32 {
    if x.is_empty() {
        return 0.0;
    }
    let mut e = 0f64;
    for v in x {
        e += (*v as f64) * (*v as f64);
    }
    (e / x.len() as f64).sqrt() as f32
}

fn loudness_gain(src: &Sources) -> f32 {
    let level = if src.separated {
        let n = src.drums.len().min(src.bass.len()).min(src.melody.len()).min(src.other.len());
        let mut e = 0f64;
        for i in 0..n {
            let v = src.drums[i] + src.bass[i] + src.melody[i] + src.other[i];
            e += (v as f64) * (v as f64);
        }
        if n == 0 { 0.0 } else { (e / n as f64).sqrt() as f32 }
    } else {
        rms(src.drums)
    };
    if level < 1e-5 { 0.0 } else { 0.1 / level }
}

type Candidate = (u32, Kind, Vec<f32>);

fn onsets(src: &Sources, sr: u32, gain: f32) -> (Vec<Candidate>, Vec<f32>, Vec<u8>, Option<(Spectro, f32)>) {
    let x = src.drums;
    let mut s = spectrogram(x, sr, gain);
    if s.frames < 8 || s.bands == 0 {
        return (Vec::new(), Vec::new(), Vec::new(), None);
    }
    let frame_ms = s.hop as f32 * 1000.0 / sr as f32;
    let mix_power: Vec<f32> = (0..s.frames).map(|t| s.power[t * s.bands..(t + 1) * s.bands].iter().sum()).collect();
    let mix_ref = 10.0 * (percentile(&mix_power, 0.9) + 1e-12).log10();
    let raw_groups: Vec<Vec<f32>> = [(0.0, LOW_EDGE), (LOW_EDGE, MID_EDGE), (MID_EDGE, HIGH_EDGE), (HIGH_EDGE, f32::MAX)]
        .iter()
        .map(|&(lo, hi)| {
            let r = group_range(&s.centers, lo, hi);
            (0..s.frames).map(|t| r.clone().map(|b| s.power[t * s.bands + b]).sum()).collect()
        })
        .collect();
    let low_bands = group_range(&s.centers, 0.0, DOWNBEAT_EDGE).end;
    let raw_low: Vec<f32> = (0..s.frames).flat_map(|t| s.power[t * s.bands..t * s.bands + low_bands].iter().cloned()).collect();
    let raw_power = s.power.clone();
    let tonal = if src.separated {
        None
    } else {
        let power = percussive(&mut s, frame_ms);
        Some((Spectro { hop: s.hop, frames: s.frames, bands: s.bands, centers: s.centers.clone(), logmag: Vec::new(), power }, mix_ref))
    };
    let flux = superflux(&s, 2);
    let typical: Vec<f32> = (0..4).map(|g| percentile(&flux.power[g], 0.9).max(1e-9)).collect();
    let frame_db: Vec<f32> = (0..s.frames)
        .map(|t| 10.0 * (s.power[t * s.bands..(t + 1) * s.bands].iter().sum::<f32>() + 1e-12).log10())
        .collect();
    let loud_floor = percentile(&frame_db, 0.9) - 42.0;
    let combine = (30.0 / frame_ms).ceil() as usize;
    let mut found: Vec<usize> = Vec::new();
    for g in 0..4 {
        let positive: Vec<f32> = flux.groups[g].iter().cloned().filter(|&x| x > 1e-6).collect();
        let scale = percentile(&positive, 0.95).max(MIN_ODF_SCALE);
        let curve: Vec<f32> = flux.groups[g].iter().map(|v| v / scale).collect();
        found.extend(pick_peaks(&curve, frame_ms, &frame_db, loud_floor));
    }
    found.sort_unstable();
    let mut peaks: Vec<usize> = Vec::new();
    for t in found {
        match peaks.last() {
            Some(&last) if t - last < combine => {}
            _ => peaks.push(t),
        }
    }

    let env_low = envelope_ms(&filtered(x, sr, 160.0, false), sr, gain);
    let env_mid = envelope_ms(&filtered(x, sr, 1500.0, true), sr, gain);
    let env_high = envelope_ms(&filtered(x, sr, 7000.0, true), sr, gain);
    let env_full = envelope_ms(x, sr, gain);

    let rise = |g: usize, t: usize| -> f32 {
        let p = &flux.power[g];
        let mut after = 0f32;
        for k in t..(t + 4).min(s.frames) {
            after = after.max(p[k]);
        }
        let mut before = f32::MAX;
        for k in t.saturating_sub(5)..t.max(1) {
            before = before.min(p[k]);
        }
        if before == f32::MAX {
            before = 0.0;
        }
        ((after - before).max(0.0) / typical[g]).min(4.0)
    };
    let gain_abs = |g: usize, t: usize| -> f32 {
        let p = &flux.power[g];
        let after = (t..(t + 4).min(s.frames)).map(|k| p[k]).fold(0f32, f32::max);
        let before = (t.saturating_sub(5)..t.max(1)).map(|k| p[k]).fold(f32::MAX, f32::min);
        (after - before.min(after)).max(0.0)
    };
    let rise_db = |g: usize, t: usize| -> f32 {
        let p = &flux.power[g];
        let after = (t..(t + 4).min(s.frames)).map(|k| p[k]).fold(0f32, f32::max);
        let before = (t.saturating_sub(5)..t.max(1)).map(|k| p[k]).fold(f32::MAX, f32::min);
        10.0 * ((after + 1e-12) / (before.min(after) + 1e-12)).log10()
    };
    let level_db = |groups: &[usize], t: usize| -> f32 {
        let peak = (t..(t + 4).min(s.frames)).map(|k| groups.iter().map(|&g| flux.power[g][k]).sum::<f32>()).fold(0f32, f32::max);
        10.0 * (peak + 1e-12).log10()
    };
    let harm_total: Vec<f32> = match &tonal {
        Some((h, _)) => (0..s.frames).map(|t| h.power[t * s.bands..(t + 1) * s.bands].iter().sum()).collect(),
        None => vec![0.0; s.frames],
    };
    let perc_total: Vec<f32> = (0..s.frames).map(|t| s.power[t * s.bands..(t + 1) * s.bands].iter().sum()).collect();
    let onset_curve: Vec<f32> = (0..s.frames).map(|t| flux.groups[0][t] + flux.groups[1][t] + flux.groups[2][t]).collect();
    let beats = tempo_beats(&onset_curve, frame_ms);
    let pos = bar_positions(&beats, frame_ms, &raw_low, low_bands, &flux.groups[0]);
    let times: Vec<f32> = peaks.iter().map(|&t| t as f32 * frame_ms).collect();
    let mut out = Vec::with_capacity(peaks.len());
    for (pi, &t) in peaks.iter().enumerate() {
        let r: Vec<f32> = (0..4).map(|g| rise(g, t)).collect();
        let gains: Vec<f32> = (0..4).map(|g| gain_abs(g, t)).collect();
        let sum: f32 = gains.iter().sum::<f32>() + 1e-12;
        let share: Vec<f32> = gains.iter().map(|g| g / sum).collect();
        let k2 = (t + 2).min(s.frames - 1);
        let total: f32 = (0..4).map(|g| flux.power[g][k2]).sum::<f32>() + 1e-12;
        let low_share = flux.power[0][k2] / total;
        let spread = flux.spread[t].max(flux.spread[(t + 1).min(s.frames - 1)]);
        let all = level_db(&[0, 1, 2, 3], t);
        let mix_peak = 10.0 * ((t..(t + 4).min(s.frames)).map(|k| mix_power[k]).fold(0f32, f32::max) + 1e-12).log10();
        let raw: Vec<f32> = (0..4)
            .map(|g| {
                let p = &raw_groups[g];
                let after = (t..(t + 4).min(s.frames)).map(|k| p[k]).fold(0f32, f32::max);
                let before = (t.saturating_sub(6)..t.max(1)).map(|k| p[k]).fold(f32::MAX, f32::min);
                10.0 * ((after + 1e-12) / (before.min(after) + 1e-12)).log10()
            })
            .collect();
        let rdb: Vec<f32> = (0..4).map(|g| rise_db(g, t)).collect();
        let lv: Vec<f32> = (0..4).map(|g| level_db(&[g], t) - mix_ref).collect();
        let hp = {
            let a = (t..(t + 3).min(s.frames)).map(|k| perc_total[k]).sum::<f32>();
            let h = (t..(t + 3).min(s.frames)).map(|k| harm_total[k]).sum::<f32>();
            10.0 * ((a + 1e-12) / (h + 1e-12)).log10()
        };
        let ms = t as f32 * frame_ms;
        let (w, at) = metric(&beats, &pos, ms, Kind::Kick);
        let sub = at.map(|(_, sub)| sub as f32).unwrap_or(-1.0);
        let bpos = at.map(|(k, _)| pos[k] as f32).unwrap_or(-1.0);
        let dens = times.iter().filter(|&&x| (x - ms).abs() <= 250.0).count() as f32;
        let prev = if pi > 0 { ms - times[pi - 1] } else { 1000.0 };
        let next = if pi + 1 < times.len() { times[pi + 1] - ms } else { 1000.0 };
        let top = r.iter().cloned().fold(0f32, f32::max);
        let broad = r.iter().filter(|&&x| x >= 0.3).count() as f32;
        let kind = if r[0] >= 0.3 && share[0] >= 0.25 && low_share >= 0.2 && rdb[0] >= 3.0 {
            Kind::Kick
        } else if r[3] >= 0.3 && share[3] >= 0.5 {
            Kind::Hat
        } else if r[2] >= 0.3 && r[1] + r[2] >= 0.6 && share[2] >= 0.15 && share[1] + share[2] >= 0.4 {
            Kind::Snare
        } else {
            Kind::Other
        };
        let env = match kind {
            Kind::Kick => &env_low,
            Kind::Snare => &env_mid,
            Kind::Hat => &env_high,
            _ => &env_full,
        };
        let approx = ((t as f32 - 1.0) * frame_ms).round() as i64;
        let at_ms = refine(env, approx).max(0) as u32;
        let mut f = Vec::with_capacity(40);
        f.extend_from_slice(&r);
        f.extend_from_slice(&share);
        f.push(low_share);
        f.push(spread);
        f.push(all - mix_ref);
        f.push(all - mix_peak);
        f.extend_from_slice(&raw);
        f.extend_from_slice(&rdb);
        f.extend_from_slice(&lv);
        f.push(hp);
        f.push(w);
        f.push(sub);
        f.push(bpos);
        f.push(dens);
        f.push(prev.min(1000.0));
        f.push(next.min(1000.0));
        f.push(top);
        f.push(broad);
        let fr = |ms: f32| (ms / frame_ms).round() as usize;
        for g in 0..4 {
            let p = &raw_groups[g];
            let peak = (t..(t + fr(30.0)).min(s.frames)).map(|k| p[k]).fold(0f32, f32::max) + 1e-12;
            let at = |ms: f32| p[(t + fr(ms)).min(s.frames - 1)];
            f.push(10.0 * ((at(80.0) + 1e-12) / peak).log10());
            f.push(10.0 * ((at(200.0) + 1e-12) / peak).log10());
        }
        let hmax = (t..(t + 4).min(s.frames)).map(|k| harm_total[k]).fold(0f32, f32::max);
        let hmin = (t.saturating_sub(6)..t.max(1)).map(|k| harm_total[k]).fold(f32::MAX, f32::min);
        f.push(10.0 * ((hmax + 1e-12) / (hmin.min(hmax) + 1e-12)).log10());
        let pmax = (t..(t + 4).min(s.frames)).map(|k| perc_total[k]).fold(0f32, f32::max) + 1e-12;
        let (h0, h1) = ((t + fr(100.0)).min(s.frames - 1), (t + fr(300.0)).min(s.frames - 1));
        let hs = (h0..=h1).map(|k| harm_total[k]).sum::<f32>() / (h1 - h0 + 1) as f32;
        f.push(10.0 * ((hs + 1e-12) / pmax).log10());
        let (t1, t0) = ((t + 1).min(s.frames - 1), t.saturating_sub(2));
        let d: Vec<f32> = (0..s.bands).map(|b| (s.logmag[t1 * s.bands + b] - s.logmag[t0 * s.bands + b]).max(0.0) + 0.01).collect();
        let arith = d.iter().sum::<f32>() / d.len() as f32;
        let geo = (d.iter().map(|x| x.ln()).sum::<f32>() / d.len() as f32).exp();
        f.push(geo / arith);
        let k2 = (t + 2).min(s.frames - 1);
        let r = group_range(&s.centers, 200.0, 8000.0);
        let row = &raw_power[k2 * s.bands..(k2 + 1) * s.bands];
        let cnt = r.len().max(1) as f32;
        let ar = r.clone().map(|b| row[b]).sum::<f32>() / cnt + 1e-12;
        let ge = (r.clone().map(|b| (row[b] + 1e-12).ln()).sum::<f32>() / cnt).exp();
        f.push(ge / ar);
        out.push((at_ms, kind, f));
    }
    (out, beats, pos, tonal)
}

const MODEL_GATE: f32 = 0.4;
const PATTERN_FLOOR: f32 = 0.6;
const PATTERN_FULL: f32 = 0.5;
const NEIGHBOR_BARS: [i64; 8] = [-4, -3, -2, -1, 1, 2, 3, 4];
const TAP_GAP_MS: i64 = 90;
const TAPS_PER_SECOND: usize = 4;
const LOCAL_MS: i64 = 3000;
const ACCENT_WEIGHT: f32 = 0.8;
const SECTION_WEIGHT: f32 = 0.8;
const SNARE_SCALE: f32 = 0.85;
const STRENGTH_FLOOR: f32 = 0.2;
const GRID_TOLERANCE_MS: f32 = 35.0;
const BEATS_PER_WINDOW: usize = 64;
const DOWNBEAT_EDGE: f32 = 1400.0;
const SECTION_FLOOR: f32 = 0.6;

fn hit_chance(f: &[f32], kind: Kind, separated: bool) -> f32 {
    let x: Vec<f32> = f.iter().cloned().chain([kind == Kind::Kick, kind == Kind::Snare, kind == Kind::Hat, kind == Kind::Other].map(|b| b as u8 as f32)).collect();
    let (base, roots, nodes): (f32, &[u16], &[(u8, f32, u16, u16, f32)]) = if separated {
        (model::STEMS_BASE, &model::STEMS_ROOTS, &model::STEMS_NODES)
    } else {
        (model::DEVICE_BASE, &model::DEVICE_ROOTS, &model::DEVICE_NODES)
    };
    let mut s = base;
    for &root in roots {
        let mut i = root as usize;
        loop {
            let (feature, threshold, left, right, value) = nodes[i];
            if feature == u8::MAX {
                s += value;
                break;
            }
            i = if x[feature as usize] <= threshold { left as usize } else { right as usize };
        }
    }
    1.0 / (1.0 + (-s).exp())
}

fn pick(cands: &[Candidate], beats: &[f32], separated: bool) -> Vec<Event> {
    let chance: Vec<f32> = cands.iter().map(|(_, k, f)| hit_chance(f, *k, separated)).collect();
    let slot: Vec<Option<i64>> = cands
        .iter()
        .map(|(t, _, _)| {
            let t = *t as f32;
            let i = beats.partition_point(|&b| b <= t);
            if i == 0 || i >= beats.len() {
                return None;
            }
            let span = (beats[i] - beats[i - 1]).max(1.0);
            Some((i as i64 - 1) * 4 + ((t - beats[i - 1]) / span * 4.0).round() as i64)
        })
        .collect();
    let mut best: std::collections::HashMap<i64, f32> = std::collections::HashMap::new();
    for (s, &c) in slot.iter().zip(&chance) {
        if let Some(s) = s {
            let e = best.entry(*s).or_insert(0.0);
            *e = e.max(c);
        }
    }
    let score: Vec<f32> = slot
        .iter()
        .zip(&chance)
        .map(|(s, &c)| {
            let repeat = s.map_or(0.0, |s| NEIGHBOR_BARS.iter().map(|k| best.get(&(s + 16 * k)).copied().unwrap_or(0.0)).sum::<f32>() / NEIGHBOR_BARS.len() as f32);
            c * (PATTERN_FLOOR + (1.0 - PATTERN_FLOOR) * (repeat / PATTERN_FULL).min(1.0))
        })
        .collect();
    let mut order: Vec<usize> = (0..cands.len()).filter(|&i| score[i] >= MODEL_GATE).collect();
    order.sort_by(|&a, &b| score[b].partial_cmp(&score[a]).unwrap());
    let mut chosen: Vec<(i64, bool, f32)> = Vec::new();
    for i in order {
        let (t, kind, f) = &cands[i];
        let t = *t as i64;
        if chosen.iter().any(|&(c, _, _)| (c - t).abs() < TAP_GAP_MS) || chosen.iter().filter(|&&(c, _, _)| (c - t).abs() <= 500).count() >= TAPS_PER_SECOND {
            continue;
        }
        chosen.push((t, *kind == Kind::Kick, f[10]));
    }
    chosen.sort_by_key(|c| c.0);
    let levels: Vec<f32> = chosen.iter().map(|c| c.2).collect();
    let song = percentile(&levels, 0.9);
    chosen
        .iter()
        .map(|&(t, kick, level)| {
            let near: Vec<f32> = chosen.iter().filter(|c| (c.0 - t).abs() <= LOCAL_MS).map(|c| c.2).collect();
            let local = percentile(&near, 0.85);
            let db = ACCENT_WEIGHT * (level - local).min(0.0) + SECTION_WEIGHT * (local - song).min(0.0);
            let strength = 10f32.powf(db / 20.0).clamp(STRENGTH_FLOOR, 1.0) * if kick { 1.0 } else { SNARE_SCALE };
            Event { t_ms: t as u32, kind: if kick { Kind::Kick } else { Kind::Snare }, strength, sharpness: if kick { 0.2 } else { 0.7 } }
        })
        .collect()
}

fn pick_peaks(odf: &[f32], frame_ms: f32, frame_db: &[f32], loud_floor: f32) -> Vec<usize> {
    let frames = odf.len();
    let pre_max = (30.0 / frame_ms).ceil() as usize;
    let post_max = (30.0 / frame_ms).ceil() as usize;
    let pre_avg = (100.0 / frame_ms).ceil() as usize;
    let post_avg = (70.0 / frame_ms).ceil() as usize;
    let combine = (30.0 / frame_ms).ceil() as usize;
    let mut prefix = vec![0f64; frames + 1];
    for t in 0..frames {
        prefix[t + 1] = prefix[t] + odf[t] as f64;
    }
    let mut peaks: Vec<usize> = Vec::new();
    for t in 0..frames {
        let v = odf[t];
        if v < PEAK_FLOOR || frame_db[(t + 2).min(frames - 1)] < loud_floor {
            continue;
        }
        let a = t.saturating_sub(pre_max);
        let b = (t + post_max).min(frames - 1);
        if (a..=b).any(|k| odf[k] > v || (odf[k] == v && k < t)) {
            continue;
        }
        let a = t.saturating_sub(pre_avg);
        let b = (t + post_avg).min(frames - 1);
        let mean = ((prefix[b + 1] - prefix[a]) / (b + 1 - a) as f64) as f32;
        if v < mean + PEAK_DELTA {
            continue;
        }
        if let Some(&last) = peaks.last() {
            if t - last < combine {
                continue;
            }
        }
        peaks.push(t);
    }
    peaks
}

fn median_filter(v: &[f32], width: usize) -> Vec<f32> {
    let half = width / 2;
    let mut out = vec![0f32; v.len()];
    let mut buf = Vec::with_capacity(width);
    for i in 0..v.len() {
        buf.clear();
        let a = i.saturating_sub(half);
        let b = (i + half).min(v.len().saturating_sub(1));
        buf.extend_from_slice(&v[a..=b]);
        let k = buf.len() / 2;
        buf.select_nth_unstable_by(k, |x, y| x.partial_cmp(y).unwrap());
        out[i] = buf[k];
    }
    out
}

const VOCAL_LOW: f32 = 250.0;
const VOCAL_HIGH: f32 = 4000.0;
const VOCAL_RISE_DB: f32 = 6.0;
const VOCAL_LOOK_MS: f32 = 80.0;
const VOCAL_HOLD_MS: f32 = 60.0;
const VOCAL_SETTLE_MS: f32 = 30.0;
const VOCAL_ONSET_DB: f32 = 10.0;
const VOCAL_RANGE_DB: f32 = 18.0;
const VOCAL_FLOOR_DB: f32 = 24.0;
const VOCAL_GAP_MS: i64 = 250;
const VOCAL_MIN: f32 = 0.2;
const VOCAL_SILENT_DB: f32 = 30.0;
const VOCAL_UNDER_MIX_DB: f32 = 20.0;
const PITCH_LOW: f32 = 300.0;
const PITCH_HIGH: f32 = 2500.0;

fn vocal_onsets(s: &Spectro, frame_ms: f32, sec: &Sections, floor_db: f32) -> Vec<Event> {
    let r = group_range(&s.centers, VOCAL_LOW, VOCAL_HIGH);
    let look = (VOCAL_LOOK_MS / frame_ms).ceil() as usize;
    let settle = (VOCAL_SETTLE_MS / frame_ms).ceil() as usize;
    let hold = settle + (VOCAL_HOLD_MS / frame_ms).ceil() as usize;
    if s.frames < look + hold + 8 || r.is_empty() {
        return Vec::new();
    }
    let count = r.len() as f32;
    let raw: Vec<f32> = (0..s.frames)
        .map(|t| {
            let row = &s.power[t * s.bands..(t + 1) * s.bands];
            let e: f32 = r.clone().map(|b| row[b]).sum();
            let geo = (r.clone().map(|b| (row[b] + 1e-12).ln()).sum::<f32>() / count).exp();
            let tonal = (1.0 - geo / (e / count + 1e-12)).clamp(0.0, 1.0).powi(2);
            10.0 * (e * tonal + 1e-12).log10()
        })
        .collect();
    let db = median_filter(&raw, ((30.0 / frame_ms).round() as usize) | 1);
    let top = percentile(&db, 0.9);
    let mut events = Vec::new();
    let mut armed = true;
    let mut last = i64::MIN / 2;
    for t in look..s.frames - hold {
        let (m, base) = (t - look..t).fold((t, f32::MAX), |a, k| if db[k] < a.1 { (k, db[k]) } else { a });
        if db[t] - base < VOCAL_RISE_DB {
            armed = true;
            continue;
        }
        if !armed {
            continue;
        }
        let peak = db[t..t + hold].iter().cloned().fold(f32::MIN, f32::max);
        let body = db[t + settle..t + hold].iter().cloned().fold(f32::MAX, f32::min);
        if body < top - VOCAL_FLOOR_DB || peak < floor_db {
            continue;
        }
        let target = (base + 0.3 * (peak - base)).max(peak - VOCAL_ONSET_DB);
        let start = (m..t + hold).find(|&k| db[k] >= target).unwrap_or(t);
        let at = (start as f32 * frame_ms).round() as i64;
        let strength = ((peak - (top - VOCAL_RANGE_DB)) / VOCAL_RANGE_DB).clamp(0.0, 1.0) * sec.gain_at(at as f32);
        if at - last < VOCAL_GAP_MS || strength < VOCAL_MIN {
            continue;
        }
        armed = false;
        last = at;
        let (mut weight, mut sum) = (0f32, 0f32);
        for k in t + settle..t + hold {
            let row = &s.power[k * s.bands..(k + 1) * s.bands];
            for b in r.clone() {
                weight += row[b];
                sum += row[b] * s.centers[b].max(1.0).log2();
            }
        }
        let pitch = if weight > 0.0 { ((sum / weight - PITCH_LOW.log2()) / (PITCH_HIGH / PITCH_LOW).log2()).clamp(0.0, 1.0) } else { 0.5 };
        events.push(Event { t_ms: at as u32, kind: Kind::Vocal, strength: 0.4 + 0.5 * strength, sharpness: pitch });
    }
    events
}

pub fn beat_grid(src: &Sources, sr: u32) -> (Vec<f32>, Vec<u8>) {
    let gain = loudness_gain(src);
    if gain == 0.0 || sr < 8000 {
        return (Vec::new(), Vec::new());
    }
    let (_, beats, pos, _) = onsets(src, sr, gain);
    (beats, pos)
}

pub fn analyze(src: &Sources, sr: u32, source: u8) -> Timeline {
    let gain = loudness_gain(src);
    let duration_ms = (src.drums.len() as u64 * 1000 / sr.max(1) as u64) as u32;
    if gain == 0.0 || sr < 8000 {
        return Timeline { duration_ms, source, events: Vec::new(), textures: Vec::new() };
    }
    let (cands, beats, pos, tonal) = onsets(src, sr, gain);
    let sec = sections(src, sr, &beats, &pos);
    let mut events = pick(&cands, &beats, src.separated);
    let voice = match tonal {
        Some(t) => Some(t),
        None if rms(src.melody) * gain >= 0.1 * 10f32.powf(-VOCAL_SILENT_DB / 20.0) => Some((spectrogram(src.melody, sr, gain), f32::MIN)),
        None => None,
    };
    if let Some((v, mix_ref)) = voice {
        events.extend(vocal_onsets(&v, v.hop as f32 * 1000.0 / sr as f32, &sec, mix_ref - VOCAL_UNDER_MIX_DB));
        events.sort_by_key(|e| e.t_ms);
    }
    Timeline { duration_ms, source, events, textures: Vec::new() }
}

fn q8(v: f32) -> u8 {
    (v.clamp(0.0, 1.0) * 255.0).round() as u8
}

impl Timeline {
    pub fn to_bytes(&self) -> Vec<u8> {
        let mut out = Vec::with_capacity(32 + self.events.len() * 8);
        out.extend_from_slice(b"STHT");
        out.extend_from_slice(&FORMAT_VERSION.to_le_bytes());
        out.extend_from_slice(&ALGO_VERSION.to_le_bytes());
        out.push(self.source);
        out.push(0);
        out.extend_from_slice(&0u16.to_le_bytes());
        out.extend_from_slice(&self.duration_ms.to_le_bytes());
        out.extend_from_slice(&(self.events.len() as u32).to_le_bytes());
        for e in &self.events {
            out.extend_from_slice(&e.t_ms.to_le_bytes());
            out.push(e.kind as u8);
            out.push(q8(e.strength));
            out.push(q8(e.sharpness));
            out.push(0);
        }
        let textures: Vec<&Texture> = self.textures.iter().filter(|t| !t.points.is_empty()).collect();
        out.extend_from_slice(&(textures.len() as u32).to_le_bytes());
        for tex in textures {
            let points = &tex.points[..tex.points.len().min(u16::MAX as usize)];
            out.push(tex.layer);
            out.push(0);
            out.extend_from_slice(&(points.len() as u16).to_le_bytes());
            out.extend_from_slice(&points[0].0.to_le_bytes());
            let mut prev = points[0].0;
            for &(t, i, s) in points {
                out.extend_from_slice(&((t - prev).min(u16::MAX as u32) as u16).to_le_bytes());
                out.push(q8(i));
                out.push(q8(s));
                prev = t;
            }
        }
        out
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const SR: u32 = 22_050;

    struct Rng(u64);

    impl Rng {
        fn next(&mut self) -> f32 {
            self.0 ^= self.0 << 13;
            self.0 ^= self.0 >> 7;
            self.0 ^= self.0 << 17;
            ((self.0 >> 40) as f32 / (1u64 << 24) as f32) * 2.0 - 1.0
        }
    }

    fn add_kick(x: &mut [f32], at: usize, amp: f32) {
        for i in 0..(SR as usize * 3 / 10) {
            if at + i >= x.len() {
                break;
            }
            let t = i as f32 / SR as f32;
            let phase = 2.0 * std::f32::consts::PI * (50.0 * t + 90.0 * (1.0 - (-t * 40.0).exp()) / 40.0);
            x[at + i] += amp * phase.sin() * (-t * 9.0).exp();
        }
    }

    fn add_noise_hit(x: &mut [f32], at: usize, amp: f32, decay: f32, rng: &mut Rng, highpass: f32) {
        let len = (SR as f32 * 0.25) as usize;
        let mut burst: Vec<f32> = (0..len).map(|_| rng.next()).collect();
        burst = filtered(&burst, SR, highpass, true);
        for i in 0..len {
            if at + i >= x.len() {
                break;
            }
            let t = i as f32 / SR as f32;
            x[at + i] += amp * burst[i] * (-t * decay).exp();
        }
    }

    fn add_pad(x: &mut [f32], from: usize, to: usize, freq: f32, amp: f32, vibrato: bool) {
        for i in from..to.min(x.len()) {
            let t = i as f32 / SR as f32;
            let wobble = if vibrato { freq * 0.02 / (2.0 * std::f32::consts::PI * 5.5) * (1.0 - (2.0 * std::f32::consts::PI * 5.5 * t).cos()) } else { 0.0 };
            let p = 2.0 * std::f32::consts::PI * (freq * t + wobble);
            let ramp = ((i - from) as f32 / (SR as f32 * 0.2)).min(1.0) * ((to - i) as f32 / (SR as f32 * 0.2)).min(1.0);
            x[i] += amp * ramp * (p.sin() + 0.5 * (2.0 * p).sin() + 0.25 * (3.0 * p).sin());
        }
    }

    struct Truth {
        at_ms: u32,
        kind: Kind,
    }

    fn beat_track(seconds: f32) -> (Vec<f32>, Vec<Truth>) {
        let mut x = vec![0f32; (SR as f32 * seconds) as usize];
        let mut rng = Rng(0x2545F4914F6CDD1D);
        let mut truth = Vec::new();
        let beat = 0.5f32;
        let mut b = 0;
        loop {
            let t = 0.4 + b as f32 * beat;
            if t > seconds - 0.5 {
                break;
            }
            let at = (t * SR as f32) as usize;
            if b % 2 == 0 {
                add_kick(&mut x, at, 0.8);
                truth.push(Truth { at_ms: (t * 1000.0) as u32, kind: Kind::Kick });
            } else {
                add_noise_hit(&mut x, at, 0.5, 18.0, &mut rng, 1200.0);
                add_kick(&mut x, at, 0.08);
                truth.push(Truth { at_ms: (t * 1000.0) as u32, kind: Kind::Snare });
            }
            let off = t + beat / 2.0;
            if off < seconds - 0.5 {
                add_noise_hit(&mut x, (off * SR as f32) as usize, 0.18, 60.0, &mut rng, 8000.0);
                truth.push(Truth { at_ms: (off * 1000.0) as u32, kind: Kind::Hat });
            }
            b += 1;
        }
        (x, truth)
    }

    fn mix(x: &[f32]) -> Sources<'_> {
        Sources { drums: x, bass: x, melody: x, other: x, separated: false }
    }

    fn drums_of(mut t: Timeline) -> Timeline {
        t.events.retain(|e| e.kind != Kind::Vocal);
        t
    }

    fn add_note(x: &mut [f32], from: usize, to: usize, freq: f32, amp: f32) {
        let edge = SR as f32 * 0.015;
        for i in from..to.min(x.len()) {
            let p = 2.0 * std::f32::consts::PI * freq * i as f32 / SR as f32;
            let ramp = ((i - from) as f32 / edge).min(1.0) * ((to - i) as f32 / edge).min(1.0);
            x[i] += amp * ramp * (p.sin() + 0.6 * (2.0 * p).sin() + 0.4 * (3.0 * p).sin() + 0.2 * (4.0 * p).sin());
        }
    }

    #[test]
    fn vocals_follow_syllables_not_drums() {
        let (mut x, _) = beat_track(10.0);
        let stray = analyze(&mix(&x), SR, SOURCE_DEVICE).events.iter().filter(|e| e.kind == Kind::Vocal).count();
        assert!(stray <= 2, "{stray} vocal events from drums alone");
        let starts = [1.0f32, 1.7, 2.3, 3.1, 3.8, 4.4, 5.3, 6.0, 6.6, 7.5, 8.2, 8.8];
        let pitches = [220.0f32, 247.0, 262.0, 294.0, 330.0, 294.0];
        for (i, &at) in starts.iter().enumerate() {
            add_note(&mut x, (at * SR as f32) as usize, ((at + 0.35) * SR as f32) as usize, pitches[i % pitches.len()], 0.3);
        }
        let t = analyze(&mix(&x), SR, SOURCE_DEVICE);
        let vocals: Vec<&Event> = t.events.iter().filter(|e| e.kind == Kind::Vocal).collect();
        let close = |e: &Event, at: f32| (e.t_ms as i64 - (at * 1000.0) as i64).abs() <= 40;
        let found = starts.iter().filter(|&&at| vocals.iter().any(|e| close(e, at))).count();
        let on_note = vocals.iter().filter(|e| starts.iter().any(|&at| close(e, at))).count();
        assert!(found as f32 >= 0.8 * starts.len() as f32, "found {found}/{} syllables, {} vocal events", starts.len(), vocals.len());
        assert!(on_note as f32 >= 0.8 * vocals.len() as f32, "{on_note}/{} vocal events on a syllable", vocals.len());
        assert!(vocals.windows(2).all(|w| w[1].t_ms - w[0].t_ms >= VOCAL_GAP_MS as u32), "vocal taps too close");
    }

    #[test]
    fn silence_yields_nothing() {
        let x = vec![0f32; SR as usize * 5];
        let t = analyze(&mix(&x), SR, SOURCE_DEVICE);
        assert!(t.events.is_empty());
        assert!(t.textures.is_empty());
        assert_eq!(t.duration_ms, 5000);
    }

    #[test]
    fn finds_every_drum_hit_on_time() {
        let (x, truth) = beat_track(12.0);
        let t = drums_of(analyze(&mix(&x), SR, SOURCE_DEVICE));
        let mut matched = 0;
        let mut right_kind = 0;
        let mut worst = 0i64;
        for tr in &truth {
            if let Some(e) = t.events.iter().find(|e| (e.t_ms as i64 - tr.at_ms as i64).abs() <= 12) {
                matched += 1;
                worst = worst.max((e.t_ms as i64 - tr.at_ms as i64).abs());
                if e.kind == tr.kind {
                    right_kind += 1;
                }
            }
        }
        let beats: Vec<&Truth> = truth.iter().filter(|tr| tr.kind != Kind::Hat).collect();
        let found_beats = beats.iter().filter(|tr| t.events.iter().any(|e| (e.t_ms as i64 - tr.at_ms as i64).abs() <= 12)).count();
        let recall = found_beats as f32 / beats.len() as f32;
        let precision = matched as f32 / t.events.len().max(1) as f32;
        assert!(recall >= 0.95, "recall {recall} ({found_beats}/{}), events {}", beats.len(), t.events.len());
        assert!(precision >= 0.9, "precision {precision}");
        assert!(right_kind as f32 >= 0.85 * matched as f32, "kinds {right_kind}/{matched}");
        assert!(worst <= 8, "worst timing error {worst} ms");
    }

    #[test]
    fn sustained_tones_do_not_fire_transients() {
        let mut x = vec![0f32; SR as usize * 10];
        add_pad(&mut x, SR as usize, SR as usize * 9, 220.0, 0.2, true);
        add_pad(&mut x, SR as usize * 2, SR as usize * 8, 55.0, 0.3, false);
        let t = drums_of(analyze(&mix(&x), SR, SOURCE_DEVICE));
        assert!(t.events.len() <= 2, "{} events from pads", t.events.len());
    }

    #[test]
    fn drums_over_a_pad_still_land() {
        let (mut x, truth) = beat_track(10.0);
        let n = x.len();
        add_pad(&mut x, 0, n, 330.0, 0.08, true);
        let t = drums_of(analyze(&mix(&x), SR, SOURCE_DEVICE));
        let beats: Vec<&Truth> = truth.iter().filter(|tr| tr.kind != Kind::Hat).collect();
        let matched = beats.iter().filter(|tr| t.events.iter().any(|e| (e.t_ms as i64 - tr.at_ms as i64).abs() <= 12)).count();
        assert!(matched as f32 >= 0.9 * beats.len() as f32, "{matched}/{}", beats.len());
    }

    #[test]
    fn density_is_capped() {
        let mut x = vec![0f32; SR as usize * 4];
        let mut rng = Rng(7);
        let mut t = 0.2;
        while t < 3.8 {
            add_noise_hit(&mut x, (t * SR as f32) as usize, 0.4, 40.0, &mut rng, 2000.0);
            t += 0.05;
        }
        let tl = drums_of(analyze(&mix(&x), SR, SOURCE_DEVICE));
        for e in &tl.events {
            let n = tl.events.iter().filter(|o| (o.t_ms as i64 - e.t_ms as i64).abs() <= 500).count();
            assert!(n <= 9, "{n} events within a second");
        }
    }

    #[test]
    fn serializes_header_and_counts() {
        let (x, _) = beat_track(4.0);
        let t = analyze(&mix(&x), SR, SOURCE_PC);
        let b = t.to_bytes();
        assert_eq!(&b[0..4], b"STHT");
        assert_eq!(u16::from_le_bytes([b[4], b[5]]), FORMAT_VERSION);
        assert_eq!(b[8], SOURCE_PC);
        let n = u32::from_le_bytes([b[16], b[17], b[18], b[19]]) as usize;
        assert_eq!(n, t.events.len());
    }
}
