use crate::transient::{percentile, Event, Kind, Sources, Texture, Timeline, LAYER_BASS, LAYER_MELODY, LAYER_VOCAL, LAYER_VOICE};
use std::collections::BTreeMap;

const CH: usize = 14;
const BETTER_VOICE: usize = 14;
const HOW_LOUD: usize = 15;
const WIDTHS: [usize; 3] = [CH, 15, 19];
const HOP: f32 = 220.0;
const FRAME_MS: f32 = HOP / 22.05;
const KICK: usize = 0;
const SNARE: usize = 1;
const HAT: usize = 2;
const TOM: usize = 3;
const BASS: usize = 4;
const VOCAL: usize = 5;
const INST: usize = 6;
const BEAT: usize = 7;
const DOWN: usize = 8;
const PRESENCE: usize = 9;
const CLASSES: usize = 7;
const KINDS: [Kind; CLASSES] = [Kind::Kick, Kind::Snare, Kind::Hat, Kind::Other, Kind::Bass, Kind::Vocal, Kind::Instrument];

const P0: usize = 28;
const P1: usize = 110;
const TEMPO_CHANGE: f32 = 100.0;
const RESTART: f32 = 12.0;
const BEAT_BIAS: f32 = 2.7;
const METER_JUMP: f32 = 8.0;
const MIN_RUN: usize = 8;
const FREE_BAR: f32 = 200.0;

const CELLS: usize = 12;
const CELL_WEIGHT: [f32; CLASSES] = [1.0, 1.0, 0.5, 0.7, 0.5, 0.2, 0.4];
const REACH_BARS: usize = 16;
const NEAR_BARS: usize = 8;
const WEAK: f32 = 0.04;
const PLAY: [f32; CLASSES] = [0.4, 0.4, 0.4, 0.4, 0.5, 0.35, 0.5];
const RARE: f32 = 0.35;
const LONE: (f32, f32) = (0.7, 0.5);
const HINT: (f32, f32) = (0.25, 0.42);
const SURE: [f32; 3] = [0.5, 0.6, 0.75];
const OVERSHADOWED: f32 = 1.2;
const RIVAL: f32 = 3.0;
const FILL_REACH: f32 = 60.0;
const CLEAR: (f32, f32) = (0.35, 0.7);

const COINCIDENT_MS: f32 = 60.0;
const FLAM_MS: f32 = 40.0;
const CLOSE_MS: f32 = 90.0;
const CLEAR_MS: f32 = 120.0;
const ROLL_MS: f32 = 45.0;
const RUN_MS: f32 = 170.0;
const BURST_MS: f32 = 2500.0;
const PHRASE_GAP: usize = 40;
const SYLLABLE_MS: f32 = 130.0;
const NEW_SYLLABLE: (f32, f32) = (3.0, 0.6);
const SURE_VOICE: (f32, f32) = (0.5, -32.0);
const APART_VOICE: (f32, f32) = (0.3, -32.0);
const BREAK: usize = 8;
const SHORTEST: usize = 15;
const VOICE_DECADE: f32 = 32.0;
const VOICE_TOP: f32 = 0.65;
const VOICE_SOFT: f32 = 0.40;
const HUM: (f32, f32) = (0.32, 0.38);
const HUM_DECADE: f32 = 26.0;
const HUM_SOFT: f32 = 0.3;
const BESIDE: f32 = 0.75;
const SWELL: f32 = 0.25;
const STAND_OUT: f32 = 1.15;
const CLEARLY: f32 = 1.3;
const JUST_HEARD: f32 = 1.5;
const CAUSED: f32 = 0.4;
const BACKBONE_RATE: f32 = 9.0;
const FULL_BACKBONE: f32 = 3.5;
const ORNAMENT_RATE: f32 = 4.6;
const TOTAL_RATE: f32 = 5.5;
const SUPPORT: f32 = 0.75;
const DOUBTED: u8 = 4;
const FAINT: f32 = 18.0;
const LOUDNESS: f32 = 0.85;
const STEADY: [f32; BASS] = [0.3, 0.2, 0.5, 0.7];
const BESIDE_BEAT: [f32; BASS] = [10.0, 14.0, 60.0, 10.0];
const FULL_FROM_DB: f32 = 0.5;
const FELT_PER_DB: (f32, f32) = (1.1, 1.4);
const THUD_RANGE: f32 = 12.0;
const CLICK: [(f32, f32); BASS] = [(20.0, 0.45), (12.0, 0.8), (8.0, 1.0), (18.0, 0.55)];
const SAME_SECTION: f64 = 0.3;

const STEP_MS: f32 = 10.0;
const MAX_POINTS: f32 = 60_000.0;
const AUDIBLE_DB: f32 = -48.0;
const LINE_DB: f32 = -40.0;
const TAP_FLOOR: f32 = 0.42;
const DRUM_FLOOR: f32 = 0.38;
const LINE_FLOOR: f32 = 0.12;
const FADE_DB: (f32, f32) = (-34.0, -14.0);
const ALONE: f32 = 0.25;
const SUB_DB: f32 = -14.0;
const SUB_LESS: f32 = 5.0;
const LONE_MS: f32 = 2500.0;
const LONE_COUNT: f32 = 3.0;

const TOUCH: [(f32, f32); CLASSES] = [(0.5, 1.12), (0.5, 1.07), (0.28, 0.42), (0.55, 1.07), (0.34, 0.65), (0.3, 0.55), (0.36, 0.72)];
const TONE: [(f32, f32); CLASSES] = [(0.0, 0.45), (0.35, 0.8), (0.6, 1.0), (0.1, 0.6), (0.0, 1.0), (0.0, 0.9), (0.0, 0.9)];
const SHARP: [(f32, f32); CLASSES] = [(0.1, 0.3), (0.5, 0.82), (0.85, 1.0), (0.15, 0.45), (0.0, 0.15), (0.35, 0.55), (0.3, 0.6)];
const REAL_DECAY: [(f32, f32); CLASSES] = [(80.0, 400.0), (50.0, 300.0), (30.0, 250.0), (60.0, 400.0), (100.0, 600.0), (80.0, 500.0), (80.0, 700.0)];
const DECAY: [(f32, f32); CLASSES] = [(76.0, 130.0), (28.0, 45.0), (8.0, 16.0), (85.0, 130.0), (70.0, 130.0), (30.0, 50.0), (40.0, 90.0)];
const LINE_TOP: [f32; 2] = [0.45, 0.3];
const BREATH: f32 = 0.6;
const BREATH_MS: f32 = 120.0;
const LINE_REST: [f32; 2] = [0.58, 0.62];
const LINE_SHARP: [(f32, f32); 3] = [(0.0, 0.2), (0.5, 0.75), (0.3, 0.6)];
const FIRST: [u8; CLASSES] = [0, 0, 3, 1, 2, 2, 2];

fn logit(p: f32) -> f32 {
    let p = p.clamp(0.02, 0.98);
    (p / (1.0 - p)).ln()
}

fn sigmoid(x: f32) -> f32 {
    1.0 / (1.0 + (-x).exp())
}

fn db(e: f32) -> f32 {
    10.0 * (e + 1e-12).log10()
}

fn power(db: f32) -> f32 {
    10f32.powf(db / 10.0)
}

fn smoothstep(x: f32, lo: f32, hi: f32) -> f32 {
    let t = ((x - lo) / (hi - lo)).clamp(0.0, 1.0);
    t * t * (3.0 - 2.0 * t)
}

fn mean(v: &[f32]) -> f32 {
    v.iter().sum::<f32>() / v.len().max(1) as f32
}

fn top(v: &[f32]) -> f32 {
    v.iter().cloned().fold(0f32, f32::max)
}

fn smooth(x: &[f32], half: usize) -> Vec<f32> {
    let mut sum = vec![0f64; x.len() + 1];
    for (i, v) in x.iter().enumerate() {
        sum[i + 1] = sum[i] + *v as f64;
    }
    (0..x.len())
        .map(|i| {
            let (a, z) = (i.saturating_sub(half), (i + half + 1).min(x.len()));
            ((sum[z] - sum[a]) / (z - a) as f64) as f32
        })
        .collect()
}

struct Filter {
    b: [f32; 3],
    a: [f32; 2],
    s: [f32; 2],
}

impl Filter {
    fn new(sr: u32, freq: f32, high: bool) -> Filter {
        let w = 2.0 * std::f32::consts::PI * (freq / sr as f32).min(0.49);
        let alpha = w.sin() * std::f32::consts::FRAC_1_SQRT_2;
        let (c, a0) = (w.cos(), 1.0 + alpha);
        let edge = if high { (1.0 + c) / 2.0 } else { (1.0 - c) / 2.0 };
        let mid = if high { -2.0 * edge } else { 2.0 * edge };
        Filter { b: [edge / a0, mid / a0, edge / a0], a: [-2.0 * c / a0, (1.0 - alpha) / a0], s: [0.0; 2] }
    }

    fn step(&mut self, x: f32) -> f32 {
        let y = self.b[0] * x + self.s[0];
        self.s[0] = self.b[1] * x - self.a[0] * y + self.s[1];
        self.s[1] = self.b[2] * x - self.a[1] * y;
        y
    }
}

type Cut = (f32, bool);
const WHOLE: Cut = (25.0, true);
const OFFSET_HZ: f32 = 18.0;

fn energy(len: usize, sr: u32, cut: Cut, x: impl Fn(usize) -> f32) -> Vec<f32> {
    let count = (len as u64 * 1000 / sr as u64) as usize;
    let mut chain = [Filter::new(sr, cut.0, cut.1), Filter::new(sr, cut.0, cut.1)];
    let keep = 1.0 - 2.0 * std::f32::consts::PI * OFFSET_HZ / sr as f32;
    let (mut last, mut steady) = (if len > 0 { x(0) } else { 0.0 }, 0f32);
    if !last.is_finite() {
        last = 0.0;
    }
    let mut out = Vec::with_capacity(count);
    let mut i = 0usize;
    for ms in 0..count {
        let end = ((ms as u64 + 1) * sr as u64 / 1000) as usize;
        let from = i;
        let mut e = 0f32;
        while i < end {
            let mut v = x(i);
            if !v.is_finite() {
                v = 0.0;
            }
            steady = v - last + keep * steady;
            last = v;
            v = steady;
            for f in chain.iter_mut() {
                v = f.step(v);
            }
            e += v * v;
            i += 1;
        }
        out.push(e / (end - from).max(1) as f32);
    }
    out
}

struct Audio {
    ms: usize,
    frames: usize,
    reference: f32,
    hit: [Vec<f32>; 4],
    line: [Vec<f32>; 3],
    bright: [Vec<f32>; 3],
    mix: Vec<f32>,
    level: [Vec<f32>; 3],
    drums: Vec<f32>,
    voice: Vec<f32>,
    better: Option<Vec<f32>>,
    apart: bool,
}

fn frame_energy(e: &[f32], frames: usize) -> Vec<f32> {
    (0..frames)
        .map(|k| {
            let c = (k as f32 * FRAME_MS).round() as usize;
            let (a, z) = (c.saturating_sub(10).min(e.len()), (c + 10).min(e.len()));
            mean(&e[a..z.max(a)])
        })
        .collect()
}

fn listen(act: &[Vec<f32>], src: &Sources, sr: u32, frames: usize) -> Audio {
    let split = src.separated;
    let apart = !split && !std::ptr::eq(src.melody, src.drums) && src.melody != src.drums;
    let len = if split { src.drums.len().min(src.bass.len()).min(src.melody.len()).min(src.other.len()) } else { src.drums.len() };
    let all = |i: usize| if split { src.drums[i] + src.bass[i] + src.melody[i] + src.other[i] } else { src.drums[i] };
    let mut jobs: Vec<(&[f32], Cut)> = vec![
        (src.drums, (160.0, false)),
        (src.drums, (160.0, true)),
        (src.drums, (1500.0, true)),
        (src.drums, (7000.0, true)),
    ];
    if split {
        jobs.extend([
            (src.bass, WHOLE),
            (src.melody, WHOLE),
            (src.other, WHOLE),
            (src.bass, (150.0, true)),
            (src.melody, (1500.0, true)),
            (src.other, (1500.0, true)),
        ]);
    }
    if apart {
        jobs.push((src.melody, WHOLE));
    }
    let (total, mut parts) = std::thread::scope(|scope| {
        let mix = scope.spawn(|| energy(len, sr, WHOLE, &all));
        let handles: Vec<_> = jobs.into_iter().map(|(x, cut)| scope.spawn(move || energy(len, sr, cut, |i| x.get(i).copied().unwrap_or(0.0)))).collect();
        (mix.join().unwrap(), handles.into_iter().map(|h| h.join().unwrap()).collect::<Vec<_>>())
    });
    let minus = |a: &[f32], b: &[f32]| a.iter().zip(b).map(|(x, y)| (x - y).max(0.0)).collect::<Vec<f32>>();
    let plus = |a: &[f32], b: &[f32]| a.iter().zip(b).map(|(x, y)| x + y).collect::<Vec<f32>>();
    let mut rest = parts.split_off(4);
    let single = if apart { rest.pop() } else { None };
    let hit = [std::mem::take(&mut parts[0]), minus(&parts[1], &parts[2]), minus(&parts[2], &parts[3]), std::mem::take(&mut parts[3])];
    let (line, bright) = if split {
        let mut it = rest.into_iter();
        let mut three = || [it.next().unwrap(), it.next().unwrap(), it.next().unwrap()];
        (three(), three())
    } else {
        let voice = plus(&hit[1], &hit[2]);
        let inst = plus(&voice, &hit[3]);
        ([hit[0].clone(), voice, inst], [vec![0.0; hit[0].len()], hit[2].clone(), plus(&hit[2], &hit[3])])
    };
    let mix = frame_energy(&total, frames);
    let reference = percentile(&mix, 0.95).max(1e-12);
    let to_db = |e: &[f32]| e.iter().map(|v| (db(*v / reference)).max(-80.0)).collect::<Vec<f32>>();
    let mix = to_db(&mix);
    let net = |c: usize| act[c].iter().zip(&mix).map(|(a, m)| if *a <= 0.0 { -80.0 } else { (60.0 * a - 60.0).min(*m) }).collect::<Vec<f32>>();
    let better = (!split && !apart && act.len() > BETTER_VOICE).then(|| net(BETTER_VOICE));
    let (level, drums, voice) = if split {
        let whole: Vec<f32> = (0..hit[0].len()).map(|i| hit.iter().map(|b| b[i]).sum()).collect();
        let level = [0, 1, 2].map(|j| to_db(&frame_energy(&line[j], frames)));
        let voice = level[1].clone();
        (level, to_db(&frame_energy(&whole, frames)), voice)
    } else {
        let near: [Vec<f32>; 4] = [net(10), net(11), net(12), net(13)];
        let all: Vec<f32> = (0..frames).map(|k| db(near.iter().map(|c| power(c[k])).sum())).collect();
        let part = |c: &[f32]| (0..frames).map(|k| (c[k] + 0.5 * (mix[k] - all[k])).max(-80.0)).collect::<Vec<f32>>();
        ([part(&near[1]), part(&near[2]), part(&near[3])], part(&near[0]), single.map_or_else(|| near[2].clone(), |e| to_db(&frame_energy(&e, frames))))
    };
    Audio { ms: total.len(), frames, reference, hit, line, bright, mix, level, drums, voice, better, apart }
}

fn beat_runs(b: &[f32]) -> Vec<Vec<usize>> {
    let n = b.len();
    let np = P1 - P0;
    if n < P1 {
        return Vec::new();
    }
    let gain: Vec<f32> = (0..n).map(|k| logit(b[k].max(0.6 * b[k.saturating_sub(1)]).max(0.6 * b[(k + 1).min(n - 1)])) + BEAT_BIAS).collect();
    let change: Vec<f32> = (0..np * np).map(|i| TEMPO_CHANGE * ((i / np + P0) as f32 / (i % np + P0) as f32 - 1.0).abs()).collect();
    let mut score = vec![f32::MIN; n * np];
    let mut from = vec![u8::MAX; n * np];
    let mut end: Vec<(f32, usize, usize)> = Vec::with_capacity(n);
    for t in 0..n {
        let start = if t >= P0 { (end[t - P0].0 - RESTART).max(0.0) } else { 0.0 };
        let mut peak = if t > 0 { end[t - 1] } else { (0.0, 0, 0) };
        for p in 0..np {
            let (mut best, mut arg) = (start, u8::MAX);
            let period = p + P0;
            if t >= period {
                let reach = period / 10 + 1;
                let row = (t - period) * np;
                for q in p.saturating_sub(reach)..(p + reach + 1).min(np) {
                    let v = score[row + q] - change[p * np + q];
                    if v > best {
                        (best, arg) = (v, q as u8);
                    }
                }
            }
            let v = best + gain[t];
            score[t * np + p] = v;
            from[t * np + p] = arg;
            if v > peak.0 {
                peak = (v, t, p);
            }
        }
        end.push(peak);
    }
    let mut runs = Vec::new();
    let (mut left, mut t, mut p) = end[n - 1];
    while left > 0.0 {
        let mut run = vec![t];
        while from[t * np + p] != u8::MAX {
            let q = from[t * np + p] as usize;
            t -= p + P0;
            p = q;
            run.push(t);
        }
        run.reverse();
        runs.push(run);
        if t < P0 || end[t - P0].0 <= RESTART {
            break;
        }
        (left, t, p) = end[t - P0];
    }
    runs.reverse();
    runs.retain(|r| r.len() >= MIN_RUN);
    runs
}

fn joined(runs: Vec<Vec<usize>>, b: &[f32]) -> Vec<Vec<f32>> {
    let fine = |k: usize| {
        let (a, z) = (k.saturating_sub(1), (k + 2).min(b.len()));
        let w: f32 = b[a..z].iter().sum();
        if w < 0.1 { k as f32 } else { (a..z).map(|i| i as f32 * b[i]).sum::<f32>() / w }
    };
    let mut out: Vec<Vec<f32>> = Vec::new();
    for run in runs {
        let run: Vec<f32> = run.into_iter().map(fine).collect();
        if let Some(last) = out.last_mut() {
            let m = last.len();
            let before = (last[m - 1] - last[m - 5]) / 4.0;
            let after = (run[4] - run[0]) / 4.0;
            let (period, gap) = (0.5 * (before + after), run[0] - last[m - 1]);
            let steps = (gap / period).round().max(1.0);
            if (before / after - 1.0).abs() < 0.06 && (gap - steps * period).abs() < 0.25 * period && steps <= 32.0 {
                let a = last[m - 1];
                last.extend((1..steps as usize).map(|i| a + gap * i as f32 / steps));
                last.extend(run);
                continue;
            }
        }
        out.push(run);
    }
    out
}

struct Bar {
    a: f32,
    z: f32,
    first: usize,
    beats: usize,
}

struct Grid {
    beats: Vec<f32>,
    pos: Vec<u8>,
    trust: Vec<f32>,
    bars: Vec<Bar>,
}

fn around(curve: &[f32], t: f32, reach: f32) -> f32 {
    let a = ((t - reach).ceil().max(0.0) as usize).min(curve.len());
    let z = (((t + reach).floor() + 1.0).max(0.0) as usize).clamp(a, curve.len());
    top(&curve[a..z])
}

fn bar_places(beats: &[f32], act: &[Vec<f32>]) -> Vec<u8> {
    let near = |c: usize, t: f32| around(&act[c], t, 2.0);
    let states: Vec<(usize, usize)> = [3usize, 4].iter().flat_map(|&m| (0..m).map(move |p| (m, p))).collect();
    let ns = states.len();
    let see: Vec<f32> = beats.iter().map(|&t| logit(near(DOWN, t)) + 1.4 + 0.6 * (near(KICK, t) - near(SNARE, t))).collect();
    let mut best: Vec<f32> = states.iter().map(|&(m, p)| if m == 4 { 1.0 } else { 0.0 } + if p == 0 { see[0] } else { 0.0 }).collect();
    let mut back = vec![0u8; beats.len() * ns];
    for (i, g) in see.iter().enumerate().skip(1) {
        let (jump, high) = best.iter().cloned().enumerate().fold((0, f32::MIN), |a, x| if x.1 > a.1 { x } else { a });
        let mut next = vec![0f32; ns];
        for (s, &(m, p)) in states.iter().enumerate() {
            let prev = if p == 0 { s + m - 1 } else { s - 1 };
            let (from, v) = if best[prev] >= high - METER_JUMP { (prev, best[prev]) } else { (jump, high - METER_JUMP) };
            next[s] = v + if p == 0 { *g } else { 0.0 };
            back[i * ns + s] = from as u8;
        }
        best = next;
    }
    let mut s = (0..ns).fold(0, |a, k| if best[k] > best[a] { k } else { a });
    let mut pos = vec![0u8; beats.len()];
    for i in (0..beats.len()).rev() {
        pos[i] = states[s].1 as u8;
        s = back[i * ns + s] as usize;
    }
    pos
}

fn free_bars(bars: &mut Vec<Bar>, a: f32, z: f32) {
    if z - a > 1.0 {
        let n = ((z - a) / FREE_BAR).round().max(1.0);
        bars.extend((0..n as usize).map(|i| Bar { a: a + (z - a) * i as f32 / n, z: a + (z - a) * (i + 1) as f32 / n, first: 0, beats: 0 }));
    }
}

fn grid(act: &[Vec<f32>]) -> Grid {
    let b = &act[BEAT];
    let frames = b.len() as f32;
    let last_seen = b.iter().rposition(|&v| v >= 0.06).unwrap_or(0) as f32;
    let mut g = Grid { beats: Vec::new(), pos: Vec::new(), trust: Vec::new(), bars: Vec::new() };
    let mut at = 0f32;
    for found in joined(beat_runs(b), b) {
        let period = (found[found.len() - 1] - found[0]) / (found.len() - 1) as f32;
        let limit = if at == 0.0 { 0.0 } else { at + period };
        let lead = (((found[0] - limit) / period).floor().max(0.0) as usize).min(32);
        let mut run: Vec<f32> = (1..=lead).rev().map(|i| (found[0] - period * i as f32).max(0.0)).collect();
        run.extend(found);
        while run[run.len() - 1] + period < frames && run[run.len() - 1] + period > last_seen {
            run.push(run[run.len() - 1] + period);
        }
        let pos = bar_places(&run, act);
        let seen: Vec<f32> = run.iter().map(|&t| around(b, t, 1.5)).collect();
        let base = g.beats.len();
        let mut starts: Vec<usize> = (0..run.len()).filter(|&i| i == 0 || pos[i] == 0).collect();
        if starts[starts.len() - 1] != run.len() - 1 {
            starts.push(run.len() - 1);
        }
        free_bars(&mut g.bars, at, run[0]);
        g.bars.extend(starts.windows(2).map(|w| Bar { a: run[w[0]], z: run[w[1]], first: base + w[0], beats: w[1] - w[0] }));
        at = run[run.len() - 1];
        g.trust.extend((0..run.len()).map(|i| (1.6 * mean(&seen[i.saturating_sub(4)..(i + 5).min(run.len())])).min(1.0)));
        g.beats.extend(run);
        g.pos.extend(pos);
    }
    free_bars(&mut g.bars, at, frames);
    if let Some(b) = g.bars.first_mut() {
        b.a = 0.0;
    }
    g
}

impl Grid {
    fn bar_of(&self, t: f32) -> usize {
        self.bars.partition_point(|b| b.a <= t).saturating_sub(1)
    }

    fn phase(&self, bar: &Bar, t: f32) -> Option<f32> {
        if bar.beats == 0 {
            return None;
        }
        let b = &self.beats[bar.first..=bar.first + bar.beats];
        let i = b.partition_point(|&x| x <= t).clamp(1, bar.beats);
        Some(((i - 1) as f32 + (t - b[i - 1]) / (b[i] - b[i - 1])).clamp(0.0, bar.beats as f32))
    }

    fn time(&self, bar: &Bar, phase: f32) -> f32 {
        let i = (phase.max(0.0) as usize).min(bar.beats - 1);
        let (a, z) = (self.beats[bar.first + i], self.beats[bar.first + i + 1]);
        a + (z - a) * (phase - i as f32)
    }
}

fn similar_bars(g: &Grid, act: &[Vec<f32>]) -> Vec<Vec<(usize, f32)>> {
    let cells: Vec<Vec<f32>> = g
        .bars
        .iter()
        .map(|bar| {
            let mut v = Vec::with_capacity(CLASSES * CELLS * bar.beats);
            for (c, weight) in CELL_WEIGHT.iter().enumerate() {
                for i in 0..bar.beats * CELLS {
                    let (a, z) = (g.time(bar, (i as f32 - 0.5) / CELLS as f32), g.time(bar, (i as f32 + 0.5) / CELLS as f32));
                    v.push(weight * around(&act[c], 0.5 * (a + z), 0.5 * (z - a).max(1.0)));
                }
            }
            let norm = v.iter().map(|x| x * x).sum::<f32>().sqrt().max(1e-6);
            v.iter_mut().for_each(|x| *x /= norm);
            v
        })
        .collect();
    (0..g.bars.len())
        .map(|b| {
            if g.bars[b].beats == 0 {
                return Vec::new();
            }
            let mut near: Vec<(usize, f32)> = (b.saturating_sub(REACH_BARS)..(b + REACH_BARS + 1).min(g.bars.len()))
                .filter(|&o| o != b && g.bars[o].beats == g.bars[b].beats)
                .map(|o| {
                    let sim: f32 = cells[b].iter().zip(&cells[o]).map(|(x, y)| x * y).sum();
                    (o, ((sim - 0.4) / 0.6).max(0.0).powi(2) * (-(b.abs_diff(o) as f32) / REACH_BARS as f32).exp())
                })
                .filter(|x| x.1 > 0.01)
                .collect();
            near.sort_by(|x, y| y.1.partial_cmp(&x.1).unwrap().then(x.0.cmp(&y.0)));
            near.truncate(NEAR_BARS);
            near
        })
        .collect()
}

#[derive(Clone)]
struct Note {
    class: usize,
    ms: f32,
    sure: f32,
    steady: f32,
    fill: bool,
    lands: bool,
    phase: Option<f32>,
    rank: u8,
    bar: usize,
    told: f32,
    loud: f32,
    sharp: f32,
    decay: f32,
}

struct Trace {
    class: usize,
    frame: usize,
    bar: usize,
    phase: Option<f32>,
    trust: f32,
    evidence: f32,
}

fn off(phase: f32, spot: f32) -> f32 {
    let d = (phase.fract() - spot).abs();
    d.min(1.0 - d)
}

fn place(phase: Option<f32>, class: usize) -> f32 {
    let Some(p) = phase else { return 0.0 };
    let v = if off(p, 0.0) < 0.07 {
        0.4
    } else if off(p, 0.5) < 0.07 {
        0.2
    } else if [0.25, 0.75, 1.0 / 3.0, 2.0 / 3.0].iter().any(|&s| off(p, s) < 0.05) {
        -0.2
    } else {
        -0.6
    };
    v * if class >= BASS { 0.5 } else { 1.0 }
}

fn traces(act: &[Vec<f32>], g: &Grid) -> Vec<Trace> {
    let mut found = Vec::new();
    for class in 0..CLASSES {
        let x = &act[class];
        let mut peaks: Vec<usize> = Vec::new();
        for k in 0..x.len() {
            if x[k] < WEAK || (k > 0 && x[k - 1] >= x[k]) || (k + 1 < x.len() && x[k + 1] > x[k]) {
                continue;
            }
            match peaks.last_mut() {
                Some(l) if k - *l < if class < BASS { 4 } else { 5 } => {
                    if x[k] > x[*l] {
                        *l = k;
                    }
                }
                _ => peaks.push(k),
            }
        }
        for frame in peaks {
            let bar = g.bar_of(frame as f32);
            let phase = g.phase(&g.bars[bar], frame as f32);
            let trust = phase.map_or(0.0, |p| g.trust[g.bars[bar].first + p as usize]);
            let rival = if class < BASS { (0..BASS).filter(|&c| c != class).map(|c| around(&act[c], frame as f32, 1.0)).fold(0f32, f32::max) } else { 0.0 };
            let doubt = if class == HAT { 0.0 } else { RIVAL * (rival - x[frame]).max(0.0) };
            found.push(Trace { class, frame, bar, phase, trust, evidence: logit(x[frame]) - doubt + trust * place(phase, class) });
        }
    }
    found
}

fn decode(act: &[Vec<f32>], g: &Grid, near: &[Vec<(usize, f32)>]) -> Vec<Note> {
    let found = traces(act, g);
    let mut chance: Vec<f32> = found.iter().map(|f| sigmoid(f.evidence)).collect();
    let mut context = vec![(0f32, 0f32); found.len()];
    for _ in 0..2 {
        let mut curve = vec![vec![0f32; act[0].len()]; CLASSES];
        for (f, &p) in found.iter().zip(&chance) {
            curve[f.class][f.frame] = smoothstep(p, CLEAR.0, CLEAR.1);
        }
        let repeat: Vec<(f32, f32)> = found
            .iter()
            .map(|f| {
                let total: f32 = near[f.bar].iter().map(|x| x.1).sum();
                match f.phase {
                    Some(p) if total > 0.0 => {
                        let hit: f32 = near[f.bar].iter().map(|&(o, w)| w * around(&curve[f.class], g.time(&g.bars[o], p), 2.6)).sum();
                        (hit / total, f.trust * total / (total + 0.4))
                    }
                    _ => (0.0, 0.0),
                }
            })
            .collect();
        let mut odd: Vec<f32> = found
            .iter()
            .zip(&repeat)
            .filter(|(f, r)| [KICK, SNARE, TOM].contains(&f.class) && act[f.class][f.frame] >= SURE[1] && r.0 < RARE)
            .map(|(f, _)| f.frame as f32)
            .collect();
        odd.sort_by(|a, b| a.partial_cmp(b).unwrap());
        for (i, (f, r)) in found.iter().zip(&repeat).enumerate() {
            let t = f.frame as f32;
            let mut others = 0f32;
            if r.0 < RARE && f.class < BASS {
                let mut last = f32::MIN;
                for &x in odd[odd.partition_point(|&x| x < t - FILL_REACH)..].iter().take_while(|&&x| x <= t + FILL_REACH) {
                    if (x - t).abs() > 4.0 && x - last > 4.0 {
                        others += 1.0;
                        last = x;
                    }
                }
            }
            let weight = match f.class {
                VOCAL => 0.0,
                BASS | INST => 0.5,
                _ => 1.0,
            };
            chance[i] = sigmoid(f.evidence + r.1 * weight * logit(r.0.clamp(0.04, 0.96)) + if others >= 2.0 { (0.9 * others).min(2.7) } else { 0.4 * others });
            context[i] = (r.0, others);
        }
    }
    (0..found.len())
        .filter(|&i| {
            let (f, (steady, others)) = (&found[i], context[i]);
            let sure = act[f.class][f.frame];
            let tune = (BASS..CLASSES).map(|c| around(&act[c], f.frame as f32, 1.0)).fold(0f32, f32::max);
            if [KICK, SNARE, TOM].contains(&f.class) && steady < RARE && sure < SURE[0] && tune > OVERSHADOWED * sure {
                return false;
            }
            let known = near[f.bar].len() >= 4;
            chance[i] >= PLAY[f.class] && (f.class >= BASS || f.class == HAT || steady >= 0.5 || others >= 2.0 && sure >= HINT.0 || sure >= if known { LONE.0 } else { LONE.1 })
        })
        .map(|i| {
            let f = &found[i];
            let fill = context[i].1 >= 2.0 && [KICK, SNARE, TOM].contains(&f.class);
            let told = act.get(HOW_LOUD + f.class).map_or(f32::NAN, |c| 60.0 * around(c, f.frame as f32, 1.0) - 50.0);
            Note { class: f.class, ms: f.frame as f32 * FRAME_MS, sure: act[f.class][f.frame], steady: context[i].0, fill, lands: false, phase: f.phase, rank: 1, bar: f.bar, told, loud: 0.0, sharp: 0.0, decay: 0.0 }
        })
        .collect()
}

fn complete(notes: &mut Vec<Note>, g: &Grid, near: &[Vec<(usize, f32)>], a: &Audio) {
    let mut bars: Vec<Vec<usize>> = vec![Vec::new(); g.bars.len()];
    for (i, n) in notes.iter().enumerate().filter(|(_, n)| n.class < BASS) {
        bars[n.bar].push(i);
    }
    let mut added: Vec<Note> = Vec::new();
    for (b, bar) in g.bars.iter().enumerate() {
        let total: f32 = near[b].iter().map(|x| x.1).sum();
        if total < 0.6 {
            continue;
        }
        let from = added.len();
        for &(o, _) in near[b].iter().take(2) {
            for &i in &bars[o] {
                let (class, phase) = (notes[i].class, notes[i].phase.unwrap_or(0.0));
                let ms = g.time(bar, phase) * FRAME_MS;
                let same = |n: &Note, t: f32| n.class == class && (n.ms - t).abs() < COINCIDENT_MS;
                if bars[b].iter().any(|&k| same(&notes[k], ms)) || added[from..].iter().any(|n| same(n, ms)) {
                    continue;
                }
                let mut level = Vec::new();
                let mut support = 0f32;
                for &(q, _) in &near[b] {
                    let t = g.time(&g.bars[q], phase) * FRAME_MS;
                    if let Some(&k) = bars[q].iter().find(|&&k| same(&notes[k], t)) {
                        support += 1.0 / near[b].len() as f32;
                        level.push(notes[k].loud);
                    }
                }
                if support < SUPPORT {
                    continue;
                }
                let mut n = Note { ms, sure: 0.5, steady: support, fill: false, phase: Some(phase), bar: b, told: f32::NAN, ..notes[i].clone() };
                measure(&mut n, a);
                if n.loud > percentile(&level, 0.5) - 9.0 {
                    added.push(n);
                }
            }
        }
    }
    notes.extend(added);
}

fn believe(notes: &mut [Note]) {
    for class in 0..CLASSES {
        let apart: Vec<f32> = notes.iter().filter(|n| n.class == class && n.told.is_finite()).map(|n| n.told - n.loud).collect();
        let shift = percentile(&apart, 0.5);
        for n in notes.iter_mut().filter(|n| n.class == class && !apart.is_empty()) {
            n.loud = if n.told.is_finite() { n.told } else { n.loud + shift };
        }
    }
}

fn bands_of(a: &Audio, class: usize) -> Vec<&[f32]> {
    match class {
        KICK => vec![&a.hit[0]],
        SNARE => vec![&a.hit[1], &a.hit[2]],
        HAT => vec![&a.hit[3]],
        TOM => vec![&a.hit[0], &a.hit[1], &a.hit[2]],
        _ => vec![&a.line[class - BASS]],
    }
}

fn measure(n: &mut Note, a: &Audio) {
    let sum = |bands: &[&[f32]], i: i64| if i < 0 || i >= a.ms as i64 { 0.0 } else { bands.iter().map(|b| b[i as usize]).sum::<f32>() };
    let part = |bands: &[&[f32]], from: i64, to: i64| (from..to).map(|i| sum(bands, i)).sum::<f32>() / (to - from) as f32;
    let bands = bands_of(a, n.class);
    let c = n.ms.round() as i64;
    let amp: Vec<f32> = (c - 60..c + 100).map(|i| part(&bands, i - 1, i + 2).sqrt()).collect();
    let low = |x: &[f32]| x.iter().cloned().fold(f32::MAX, f32::min);
    let rise = |i: usize| (top(&amp[i..i + 10]) - low(&amp[i - 10..i])).max(0.0);
    let reach = if n.class >= BASS { 28 } else { 22 };
    let best = (60 - reach..=60 + reach).map(|i| (i, rise(i) * (-((i as f32 - 60.0) / 18.0).powi(2)).exp())).fold((60, 0f32), |x, y| if y.1 > x.1 { y } else { x });
    if best.1 > 1e-7 {
        let i = best.0;
        let peak = (i..i + 10).fold(i, |x, y| if amp[y] > amp[x] { y } else { x });
        let base = low(&amp[i - 10..=peak]);
        let target = base + 0.25 * (amp[peak] - base);
        let mut at = peak;
        while at > i - 10 && amp[at - 1] >= target {
            at -= 1;
        }
        n.ms = ((c - 60 + at as i64) as f32).max(0.0);
    }
    let t = n.ms.round() as i64;
    let quiet = part(&bands, t - 22, t - 4);
    let (peak, peak_at) = (0..8).map(|s| (part(&bands, t + s * 6, t + s * 6 + 10), t + s * 6 + 5)).fold((0f32, t), |x, y| if y.0 > x.0 { y } else { x });
    let body = part(&bands, t - 4, t + 50);
    n.loud = db((body - 0.7 * quiet.min(part(&bands, t - 54, t - 4))).max(0.05 * body) / a.reference);
    if n.class < BASS {
        let share: Vec<f32> = a.hit.iter().map(|b| (part(&[b], t, t + 30) - part(&[b], t - 22, t - 4)).max(0.0).sqrt()).collect();
        n.sharp = (0.35 * share[1] + 0.7 * share[2] + share[3]) / share.iter().sum::<f32>().max(1e-9);
    } else {
        let j = n.class - BASS;
        n.sharp = (part(&[&a.bright[j]], t, t + 60) / part(&[&a.line[j]], t, t + 60).max(1e-12)).clamp(0.0, 1.0).sqrt();
    }
    let floor = if quiet < 0.5 * peak { quiet } else { 0.0 };
    let (mut lowest, mut fall, mut length) = (f32::MAX, 0f32, 0f32);
    for s in 1..100 {
        let at = peak_at + s * 6;
        let e = (part(&bands, at - 10, at + 10) - floor).max(1e-5 * peak);
        if e > 4.0 * lowest {
            break;
        }
        lowest = lowest.min(e);
        let d = db(peak - floor) - db(e);
        if d > fall {
            (fall, length) = (d, (at - t) as f32);
        }
        if d >= 12.0 {
            break;
        }
    }
    n.decay = if fall < 6.0 { f32::NAN } else { length * 20.0 / fall };
}

fn rise(n: &Note, a: &Audio) -> f32 {
    let line = &a.line[n.class - BASS];
    let at = n.ms as usize;
    let part = |from: usize, to: usize| db(mean(&line[from.min(a.ms)..to.min(a.ms)]) + 1e-6 * a.reference);
    part(at, at + 40) - part(at.saturating_sub(45), at.saturating_sub(5))
}

struct Section {
    a: f32,
    z: f32,
    bars: std::ops::Range<usize>,
    group: usize,
    keep: [u8; CLASSES],
    order: [usize; 3],
    bare: f32,
}

fn loud(c: &[f32], a: f32, z: f32) -> f32 {
    let (x, y) = ((a as usize).min(c.len()), (z as usize).min(c.len()));
    db(c[x..y.max(x)].iter().map(|&v| power(v)).sum::<f32>() / (y.max(x) - x).max(1) as f32)
}

fn sections(g: &Grid, a: &Audio, notes: &[Note]) -> Vec<Section> {
    const D: usize = 8;
    let n = g.bars.len();
    let curves = [&a.drums, &a.level[0], &a.level[1], &a.level[2]];
    let mut rows: Vec<[f64; D]> = g
        .bars
        .iter()
        .map(|bar| {
            let mut row = [0f64; D];
            for (r, c) in row.iter_mut().zip(curves) {
                *r = loud(c, bar.a, bar.z).max(-36.0) as f64 / 10.0;
            }
            row
        })
        .collect();
    for note in notes.iter().filter(|n| n.class < BASS) {
        let (d, scale) = [(4, 0.5), (5, 0.6), (6, 0.2), (7, 0.3)][note.class];
        let secs = ((g.bars[note.bar].z - g.bars[note.bar].a) * FRAME_MS / 1000.0).max(0.2);
        let v = &mut rows[note.bar][d];
        *v = (*v + (scale / secs) as f64).min(2.0);
    }
    let mut sum = vec![[0f64; D]; n + 1];
    let mut square = vec![0f64; n + 1];
    for (i, r) in rows.iter().enumerate() {
        square[i + 1] = square[i] + r.iter().map(|v| v * v).sum::<f64>();
        for d in 0..D {
            sum[i + 1][d] = sum[i][d] + r[d];
        }
    }
    let cost = |x: usize, z: usize| square[z] - square[x] - (0..D).map(|d| (sum[z][d] - sum[x][d]).powi(2)).sum::<f64>() / (z - x) as f64;
    let mut best = vec![(0f64, 0usize); n + 1];
    for z in 1..=n {
        best[z] = (f64::MAX, 0);
        for x in z.saturating_sub(48)..z {
            let price = match z - x {
                1 => 3.8,
                len if len % 4 == 0 => 1.6,
                len if len % 2 == 0 => 2.2,
                _ => 2.8,
            };
            let v = best[x].0 + cost(x, z) + price;
            if v < best[z].0 {
                best[z] = (v, x);
            }
        }
    }
    let mut cuts = vec![n];
    while cuts[cuts.len() - 1] > 0 {
        cuts.push(best[cuts[cuts.len() - 1]].1);
    }
    cuts.reverse();
    let mut kinds: Vec<([f64; D], f64)> = Vec::new();
    cuts.windows(2)
        .map(|w| {
            let len = (w[1] - w[0]) as f64;
            let row: [f64; D] = std::array::from_fn(|d| (sum[w[1]][d] - sum[w[0]][d]) / len);
            let far = |k: &([f64; D], f64)| (0..D).map(|d| (k.0[d] - row[d]).powi(2)).sum::<f64>();
            let best = (0..kinds.len()).min_by(|&x, &y| far(&kinds[x]).partial_cmp(&far(&kinds[y])).unwrap()).filter(|&k| far(&kinds[k]) < SAME_SECTION);
            let group = best.unwrap_or(kinds.len());
            match best {
                Some(k) => {
                    let (m, n) = kinds[k];
                    kinds[k] = (std::array::from_fn(|d| (m[d] * n + row[d] * len) / (n + len)), n + len);
                }
                None => kinds.push((row, len)),
            }
            Section { a: g.bars[w[0]].a * FRAME_MS, z: g.bars[w[1] - 1].z * FRAME_MS, bars: w[0]..w[1], group, keep: [0; CLASSES], order: [0, 1, 2], bare: 0.0 }
        })
        .collect()
}

struct Roll {
    hits: Vec<f32>,
    loud: f32,
}

fn rolls(notes: &mut Vec<Note>) -> Vec<Roll> {
    let mut out = Vec::new();
    let mut inner = vec![false; notes.len()];
    for class in [SNARE, TOM] {
        let own: Vec<usize> = (0..notes.len()).filter(|&i| notes[i].class == class).collect();
        let mut from = 0;
        for k in 1..=own.len() {
            if k < own.len() && notes[own[k]].ms - notes[own[k - 1]].ms < ROLL_MS {
                continue;
            }
            if k - from >= 4 {
                out.push(Roll { hits: own[from..k].iter().map(|&i| notes[i].ms).collect(), loud: own[from..k].iter().map(|&i| notes[i].loud).fold(f32::MIN, f32::max) });
                own[from + 1..k - 1].iter().for_each(|&i| inner[i] = true);
            }
            from = k;
        }
    }
    let mut i = 0;
    notes.retain(|_| {
        i += 1;
        !inner[i - 1]
    });
    out
}

fn drum(n: &Note) -> bool {
    matches!(n.class, KICK | SNARE | TOM)
}

fn bursts(notes: &mut [Note]) {
    let own: Vec<usize> = (0..notes.len()).filter(|&i| drum(&notes[i])).collect();
    let mut from = 0;
    for k in 1..=own.len() {
        if k < own.len() && notes[own[k]].ms - notes[own[k - 1]].ms < RUN_MS {
            continue;
        }
        if k - from >= 3 && notes[own[k - 1]].ms - notes[own[from]].ms < BURST_MS {
            own[from..k].iter().for_each(|&i| notes[i].fill = true);
        }
        if k - from >= 4 {
            let gap = (notes[own[k - 1]].ms - notes[own[from]].ms) / (k - 1 - from) as f32;
            let next = own.get(k).filter(|&&i| notes[i].ms - notes[own[k - 1]].ms < 2.3 * gap);
            notes[*next.unwrap_or(&own[k - 1])].lands = true;
        }
        from = k;
    }
}

fn kept(n: &Note, keep: &[u8; CLASSES]) -> bool {
    match keep[n.class] {
        0 => false,
        DOUBTED => n.sure > SURE[2] || n.steady > 0.5 || n.fill && n.sure > SURE[0],
        rank => n.fill || n.rank <= rank,
    }
}

fn rate(notes: &[&Note], keep: &[u8; CLASSES], secs: f32) -> f32 {
    let mut last = f32::MIN;
    let mut count = 0f32;
    for n in notes.iter().filter(|n| kept(n, keep)) {
        if n.ms - last >= COINCIDENT_MS {
            count += 1.0;
            last = n.ms;
        }
    }
    count / secs
}

fn arrange(parts: &mut [Section], notes: &mut [Note], a: &Audio) {
    let groups = parts.iter().map(|s| s.group + 1).max().unwrap_or(0);
    for group in 0..groups {
        let spans: Vec<(f32, f32)> = parts.iter().filter(|s| s.group == group).map(|s| (s.a, s.z)).collect();
        let inside = |ms: f32| spans.iter().any(|s| ms >= s.0 && ms < s.1);
        let length = spans.iter().map(|s| s.1 - s.0).sum::<f32>();
        let secs = (length / 1000.0).max(1.0);
        let spot = |lo: f32, hi: f32| notes.iter().filter(|n| n.class < BASS && inside(n.ms) && n.phase.is_some_and(|p| (lo..hi).contains(&p.fract()))).count();
        let half = if spot(0.61, 0.73) > 2 * spot(0.44, 0.56) { 2.0 / 3.0 } else { 0.5 };
        for n in notes.iter_mut().filter(|n| inside(n.ms)) {
            n.rank = match n.phase {
                None => 1,
                Some(p) if off(p, 0.0) < 0.1 => 1,
                Some(p) if off(p, half) < 0.09 => 2,
                _ => 3,
            };
        }
        let mine: Vec<&Note> = notes.iter().filter(|n| inside(n.ms)).collect();
        let count = |c: usize, r: u8| mine.iter().filter(|n| n.class == c && n.rank <= r).count() as f32;
        let mut keep = [0u8; CLASSES];
        for c in [KICK, SNARE, TOM] {
            let own: Vec<&&Note> = mine.iter().filter(|n| n.class == c).collect();
            let share = |f: &dyn Fn(&Note) -> bool| own.iter().filter(|n| f(n)).count() as f32 / own.len().max(1) as f32;
            keep[c] = if share(&|n| n.sure > SURE[1]) > 0.5 || share(&|n| n.steady > 0.5) > 0.5 { 3 } else { DOUBTED };
        }
        let whole = |c: &[f32]| db(spans.iter().map(|s| power(loud(c, s.0 / FRAME_MS, s.1 / FRAME_MS)) * (s.1 - s.0)).sum::<f32>() / length.max(1.0));
        if whole(&a.drums) < whole(&a.mix) - FAINT {
            keep[..BASS].fill(0);
        }
        let calm: Vec<&Note> = mine.iter().filter(|n| !n.fill).cloned().collect();
        for (c, r) in [(TOM, 2), (KICK, 2), (SNARE, 2), (TOM, 1), (KICK, 1)] {
            if rate(&calm, &keep, secs) <= BACKBONE_RATE {
                break;
            }
            if keep[c] == DOUBTED {
                continue;
            }
            keep[c] = r;
        }
        let bone = rate(&mine, &keep, secs);
        let bare = 1.0 - smoothstep(bone, 0.3, 1.4);
        let level = [0, 1, 2].map(|j| whole(&a.level[j]));
        let mut extra: Vec<(usize, f32)> = [(INST, level[2]), (BASS, level[0]), (VOCAL, level[1] - 2.0 + 4.0 * bare), (HAT, whole(&a.drums) - 3.0 - 20.0 * bare)]
            .into_iter()
            .filter(|&(c, salience)| salience > -26.0 && count(c, 3) >= 3.0 && count(c, 3) / secs >= 0.2)
            .filter(|&(c, _)| c == HAT || mine.iter().filter(|n| n.class == c && rise(n, a) >= JUST_HEARD).count() as f32 >= CAUSED * count(c, 3))
            .map(|(c, salience)| {
                let regular = mean(&mine.iter().filter(|n| n.class == c).map(|n| n.steady).collect::<Vec<f32>>());
                (c, salience + 12.0 * (1.0 - bare) * regular)
            })
            .collect();
        extra.sort_by(|x, y| y.1.partial_cmp(&x.1).unwrap());
        let mut room = if bone > FULL_BACKBONE { 0 } else if bare > 0.7 { 2 } else { 1 };
        for (c, _) in extra {
            for r in [3u8, 2, 1] {
                let mut with = keep;
                with[c] = r;
                if room > 0 && count(c, r) >= 0.4 * count(c, 3) && count(c, r) / secs <= ORNAMENT_RATE && rate(&mine, &with, secs) <= TOTAL_RATE {
                    keep = with;
                    room -= 1;
                    break;
                }
            }
        }
        let mut order = [(0usize, level[0] + 3.0 - 3.0 * bare), (1, level[1] + 1.0 + 3.0 * bare), (2, level[2])];
        order.sort_by(|x, y| y.1.partial_cmp(&x.1).unwrap());
        for s in parts.iter_mut().filter(|s| s.group == group) {
            s.order = order.map(|o| o.0);
            s.keep = keep;
            s.bare = bare;
        }
    }
    for i in 1..parts.len() {
        if parts[i].bars.len() < 4 && parts[i].bare < 0.5 && parts[i - 1].bare < 0.5 {
            for c in [HAT, BASS, VOCAL, INST] {
                parts[i].keep[c] = parts[i - 1].keep[c];
            }
        }
    }
}

fn section_at(parts: &[Section], ms: f32) -> usize {
    parts.partition_point(|s| s.a <= ms).saturating_sub(1)
}

struct Mood {
    gain: Vec<f32>,
    steps: Vec<f32>,
    reference: Vec<f32>,
}

fn mood(a: &Audio, g: &Grid, parts: &[Section], notes: &[Note]) -> Mood {
    const BLOCK: usize = 50;
    let near: Vec<f32> = smooth(&a.mix.iter().map(|&v| power(v)).collect::<Vec<f32>>(), 75).into_iter().map(db).collect();
    let high = |c: &[f32]| c.iter().cloned().fold(-80f32, f32::max);
    let tops: Vec<f32> = near.chunks(BLOCK).map(high).collect();
    let wide: Vec<f32> = (0..near.len()).map(|k| high(&tops[(k / BLOCK).saturating_sub(8)..(k / BLOCK + 9).min(tops.len())])).collect();
    let mut hits = vec![0f32; g.bars.len()];
    for n in notes.iter().filter(|n| n.class < BASS) {
        hits[n.bar] += 1.0;
    }
    let drive: Vec<f32> = g
        .bars
        .iter()
        .zip(&hits)
        .map(|(b, h)| {
            let (x, z) = (((b.a * FRAME_MS) as usize).min(a.ms), ((b.z * FRAME_MS) as usize).min(a.ms));
            let level = loud(&a.mix, b.a, b.z).max(-30.0);
            let crisp = [&a.hit[2], &a.hit[3], &a.bright[1], &a.bright[2]].iter().map(|c| mean(&c[x..z.max(x)])).sum::<f32>();
            level / 3.0 + (h / ((b.z - b.a) * FRAME_MS / 1000.0).max(0.2)).min(8.0) / 2.5 + (db(crisp / a.reference) - level).clamp(-30.0, 0.0) / 5.0
        })
        .collect();
    let score: Vec<f32> = parts.iter().map(|s| mean(&drive[s.bars.clone()])).collect();
    let weighted: Vec<f32> = parts.iter().zip(&score).flat_map(|(s, &v)| std::iter::repeat_n(v, s.bars.len())).collect();
    let (best, worst) = (percentile(&weighted, 0.9), percentile(&weighted, 0.1));
    let steps: Vec<f32> = score.iter().map(|v| 1.0 - 0.5 * ((best - v) / (best - worst).max(3.0)).clamp(0.0, 1.0)).collect();
    let mut gain = vec![1f32; a.frames];
    for (i, s) in parts.iter().enumerate() {
        let (x, z) = ((s.a / FRAME_MS) as usize, ((s.z / FRAME_MS).ceil() as usize).min(a.frames));
        let own = loud(&a.mix, x as f32, z as f32);
        let len = s.bars.len().min(4);
        let last = &drive[s.bars.end - len..s.bars.end];
        let grows = len == 4 && mean(&last[2..]) > mean(&last[..2]) + 0.4;
        let goal = if grows && i + 1 < steps.len() { (steps[i + 1] - steps[i]).max(0.0) * 0.85 } else { 0.0 };
        let ramp = g.bars[s.bars.end - len].a;
        for k in x..z {
            let up = ((k as f32 - ramp) / (z as f32 - ramp).max(1.0)).clamp(0.0, 1.0).powf(1.7);
            gain[k] = ((steps[i] + goal * up) * (1.0 + 0.02 * (near[k] - own).clamp(-30.0, 5.0))).min(1.0);
        }
    }
    Mood { gain, steps, reference: smooth(&wide, 200).iter().map(|&v| 0.6 * v.clamp(-36.0, 0.0)).collect() }
}

fn metre(n: &Note, g: &Grid) -> f32 {
    let Some(p) = n.phase.filter(|_| !n.fill) else { return 0.6 };
    match (n.rank, g.pos.get(g.bars[n.bar].first + p.round() as usize)) {
        (2, _) => 0.4,
        (3, _) => 0.15,
        (_, Some(0)) => 1.0,
        (_, Some(1 | 3)) if n.class == SNARE => 1.0,
        (_, Some(2)) if g.bars[n.bar].beats == 4 => 0.8,
        _ => 0.6,
    }
}

fn scale(v: f32, from: (f32, f32), to: (f32, f32)) -> f32 {
    to.0 + (to.1 - to.0) * ((v - from.0) / (from.1 - from.0)).clamp(0.0, 1.0)
}

fn colour(played: &mut [Note], parts: &[Section], g: &Grid, mood: &Mood, separated: bool) {
    let all = |c: usize, f: fn(&Note) -> f32, q: f32| percentile(&played.iter().filter(|n| n.class == c).map(f).collect::<Vec<f32>>(), q);
    let stats: Vec<[f32; 4]> = (0..CLASSES).map(|c| [all(c, |n| n.loud, 0.9), all(c, |n| n.loud, 0.1), all(c, |n| n.sharp, 0.5), all(c, |n| n.decay, 0.5)]).collect();
    let key = |n: &Note| (section_at(parts, n.ms), n.class, n.phase.map_or(-1, |p| (p * 4.0).round() as i32));
    let mut groups: BTreeMap<(usize, usize, i32), [Vec<f32>; 2]> = BTreeMap::new();
    for n in played.iter().filter(|n| !n.fill) {
        let v = groups.entry(key(n)).or_default();
        v[0].push(n.loud);
        v[1].push(n.decay);
    }
    let beat = stats[KICK][0].max(stats[SNARE][0]);
    let middle: BTreeMap<_, [f32; 2]> = groups.into_iter().map(|(k, v)| (k, [0, 1].map(|i| percentile(&v[i], 0.5)))).collect();
    for n in played.iter_mut() {
        let c = n.class;
        let m = middle.get(&key(n)).copied().unwrap_or([n.loud, n.decay]);
        let [high, low, tone, ring] = stats[c];
        let k = ((n.ms / FRAME_MS) as usize).min(mood.gain.len() - 1);
        let sharp = scale(n.sharp.clamp(tone - 0.2, tone + 0.2), TONE[c], SHARP[c]);
        let real = (n.decay - 0.5 * (n.decay - m[1])).clamp(0.6 * ring, 1.6 * ring).max(1.0);
        let decay = scale(real.ln(), (REAL_DECAY[c].0.ln(), REAL_DECAY[c].1.ln()), DECAY[c]);
        if drum(n) {
            let sure = separated || n.told.is_finite();
            let level = if sure { n.loud } else { n.loud - STEADY[c] * (n.loud - m[0]) };
            let under = if n.told.is_finite() { high.max(beat - BESIDE_BEAT[c]) - FULL_FROM_DB - level } else { high - level };
            let under = under.max(0.0) * if sure { FELT_PER_DB.1 } else { FELT_PER_DB.0 };
            let thud = if n.lands && under < 6.0 { 1.0 } else { 1.0 - (under / THUD_RANGE).min(1.0) };
            n.loud = (TOUCH[c].1 * 10f32.powf(-under / 27.0) * (LOUDNESS + (1.0 - LOUDNESS) * metre(n, g)) * mood.gain[k]).clamp(DRUM_FLOOR, 1.0);
            n.sharp = sharp + (1.0 - thud) * (CLICK[c].1 - sharp).max(0.0);
            n.decay = CLICK[c].0 + thud * (decay - CLICK[c].0);
            if n.lands && under < 6.0 {
                n.loud = (1.12 * n.loud).min(1.0);
                n.decay *= 1.3;
            }
            continue;
        }
        let accent = n.loud - m[0] > 4.0;
        let level = if separated || n.told.is_finite() || (n.loud - m[0]).abs() > 4.0 { n.loud } else { 0.5 * (n.loud + m[0]) };
        let v = (1.0 + (level - high) / (high - low).clamp(5.0, 12.0)).clamp(0.0, 1.0);
        let (mut lo, mut hi) = TOUCH[c];
        if c >= BASS {
            let bare = parts[section_at(parts, n.ms)].bare;
            (lo, hi) = (lo + 0.09 * bare, hi + 0.13 * bare);
        }
        let touch = (lo + (hi - lo) * (LOUDNESS * v + (1.0 - LOUDNESS) * metre(n, g))) * if accent { 1.2 } else { 1.0 };
        n.loud = (touch * mood.gain[k]).clamp(TAP_FLOOR, 1.0);
        n.sharp = (sharp + if accent { 0.05 } else { 0.0 }).min(1.0);
        n.decay = decay;
    }
}

fn perform(parts: &[Section], notes: &[Note], g: &Grid, mood: &Mood, separated: bool) -> Vec<Event> {
    let mut played: Vec<Note> = notes.iter().filter(|n| kept(n, &parts[section_at(parts, n.ms)].keep)).cloned().collect();
    colour(&mut played, parts, g, mood, separated);
    let mut order: Vec<usize> = (0..played.len()).collect();
    order.sort_by(|&x, &y| {
        let (a, b) = (&played[x], &played[y]);
        FIRST[a.class].cmp(&FIRST[b.class]).then(b.loud.partial_cmp(&a.loud).unwrap()).then(x.cmp(&y))
    });
    let mut taken: BTreeMap<i64, usize> = BTreeMap::new();
    for i in order {
        let guest = played[i].clone();
        let gap = |n: &Note| (n.ms - guest.ms).abs();
        let near: Vec<usize> = taken.range((guest.ms - CLEAR_MS) as i64..=(guest.ms + CLEAR_MS) as i64).map(|(_, &j)| j).collect();
        let host = near.iter().cloned().min_by(|&x, &y| gap(&played[x]).partial_cmp(&gap(&played[y])).unwrap());
        let one = |n: &Note| gap(n) < if drum(n) && drum(&guest) { FLAM_MS } else { COINCIDENT_MS };
        if let Some(j) = host.filter(|&j| one(&played[j])) {
            let host = &mut played[j];
            if guest.class != HAT {
                host.loud = (host.loud * (1.0 + 0.1 * guest.loud / host.loud.max(guest.loud))).min(1.0);
            }
            match (host.class, guest.class) {
                (KICK, SNARE) | (SNARE, KICK) => {
                    host.class = SNARE;
                    host.sharp = (host.loud * host.sharp + guest.loud * guest.sharp) / (host.loud + guest.loud);
                    host.decay = host.decay.max(guest.decay);
                }
                (KICK, BASS) => host.decay = (host.decay + 40.0).min(140.0),
                _ => {}
            }
            continue;
        }
        let hidden = near.iter().any(|&j| {
            let h = &played[j];
            let part = guest.loud / h.loud;
            if drum(h) && drum(&guest) {
                return gap(h) < COINCIDENT_MS && guest.sure < HINT.1;
            }
            (gap(h) < CLOSE_MS && part < 0.7) || (gap(h) < CLEAR_MS && (part < 0.4 || guest.class == HAT)) || (h.ms > guest.ms && gap(h) < 100.0 && h.class <= SNARE && part < 0.5)
        });
        if !hidden {
            taken.insert(guest.ms as i64, i);
        }
    }
    let mut events: Vec<Event> = taken
        .into_values()
        .map(|i| {
            let n = &played[i];
            Event { t_ms: n.ms.round() as u32, kind: KINDS[n.class], strength: n.loud, sharpness: n.sharp, decay_ms: n.decay }
        })
        .collect();
    let bone = |e: &Event| matches!(e.kind, Kind::Kick | Kind::Snare | Kind::Other);
    for i in 0..events.len() {
        if bone(&events[i]) && (i == 0 || events[i].t_ms - events[i - 1].t_ms >= 2000) {
            events[i].strength = (1.25 * events[i].strength).clamp(0.6, 1.0);
        }
    }
    for i in 1..parts.len() {
        if mood.steps[i] >= 0.9 && mood.steps[i] - mood.steps[i - 1] >= 0.12 {
            let k = events.partition_point(|e| (e.t_ms as f32) < parts[i].a - 60.0);
            if let Some(e) = events.get_mut(k).filter(|e| bone(e) && (e.t_ms as f32) < parts[i].a + 150.0) {
                e.strength = 1.0;
                e.decay_ms = e.decay_ms.max(110.0);
            }
        }
    }
    events.retain(|e| e.kind != Kind::Vocal);
    without_strays(events)
}

fn without_strays(events: Vec<Event>) -> Vec<Event> {
    let end = events.last().map_or(0.0, |e| e.t_ms as f32);
    let stray = |i: usize| {
        let e = &events[i];
        let share = ((e.t_ms as f32).min(LONE_MS) + (end - e.t_ms as f32).min(LONE_MS)) / (2.0 * LONE_MS);
        let near = |x: &&Event| (x.t_ms as f32 - e.t_ms as f32).abs() <= LONE_MS;
        let beside = events[..i].iter().rev().take_while(near).count() + events[i + 1..].iter().take_while(near).count();
        if matches!(e.kind, Kind::Kick | Kind::Snare) || beside as f32 > LONE_COUNT * share {
            return false;
        }
        let gaps = |same: &mut dyn Iterator<Item = &Event>| {
            let t: Vec<f32> = same.filter(|x| x.kind == e.kind).take(2).map(|x| (x.t_ms as f32 - e.t_ms as f32).abs()).collect();
            [t.first().copied(), t.get(1).map(|v| v - t[0])]
        };
        let (before, after) = (gaps(&mut events[..i].iter().rev()), gaps(&mut events[i + 1..].iter()));
        let even = |x: Option<f32>, y: Option<f32>| matches!((x, y), (Some(x), Some(y)) if x.max(y) < 4500.0 && (x - y).abs() < 0.12 * x.max(y));
        !(even(before[0], after[0]) || even(before[0], before[1]) || even(after[0], after[1]))
    };
    let keep: Vec<bool> = (0..events.len()).map(|i| !stray(i)).collect();
    events.into_iter().zip(keep).filter(|(_, k)| *k).map(|(e, _)| e).collect()
}

struct Voice {
    level: Vec<f32>,
    sure: Vec<bool>,
    lead: Vec<f32>,
    line: Vec<f32>,
    hum: Vec<f32>,
}

fn spans(found: &[usize], gap: usize, shortest: usize) -> Vec<(usize, usize)> {
    let mut out: Vec<(usize, usize)> = Vec::new();
    for &k in found {
        match out.last_mut().filter(|l| k - l.1 <= gap) {
            Some(l) => l.1 = k + 1,
            None => out.push((k, k + 1)),
        }
    }
    out.retain(|s| s.1 - s.0 >= shortest);
    out
}

fn swells(x: &[f32], half: usize, release_ms: f32) -> Vec<f32> {
    let fall = 1.0 - (-FRAME_MS / release_ms).exp();
    let mut held = 0f32;
    smooth(&smooth(x, half), half)
        .into_iter()
        .map(|v| {
            held = if v >= held { v } else { held + fall * (v - held) };
            if held < 0.03 { 0.0 } else { held }
        })
        .collect()
}

fn listen_to_voice(a: &Audio, heard: &[f32], presence: &[f32], drums: &[f32], separated: bool) -> Voice {
    let mut level = heard.to_vec();
    if !separated && !a.apart {
        for ms in drums {
            let k = (ms / FRAME_MS).round() as usize;
            let (x, z) = (k.saturating_sub(3), (k + 11).min(a.frames - 1));
            let (from, to) = (level[x.min(z)], level[z]);
            for i in x..=z {
                level[i] = level[i].min(from + (to - from) * (i - x) as f32 / (z - x).max(1) as f32);
            }
        }
    }
    let level = smooth(&level, 2);
    let least = if a.apart { APART_VOICE } else { SURE_VOICE };
    let found: Vec<usize> = (0..a.frames).filter(|&k| presence[k] > least.0 && level[k] > least.1).collect();
    let mut sure = vec![false; a.frames];
    spans(&found, BREAK, SHORTEST).iter().for_each(|&(x, z)| sure[x..z].fill(true));
    let heard: Vec<f32> = (0..a.frames).filter(|&k| sure[k]).map(|k| level[k]).collect();
    let shape = |loudest: f32, decade: f32, soft: f32| {
        let own = percentile(&heard, loudest);
        (0..a.frames).map(|k| if sure[k] { (10f32.powf((level[k] - own).min(0.0) / decade).powi(8) + soft.powi(8)).powf(0.125).min(1.0) } else { 0.0 }).collect::<Vec<f32>>()
    };
    let mut lead = vec![0f32; a.frames];
    for (x, z) in spans(&(0..a.frames).filter(|&k| sure[k]).collect::<Vec<usize>>(), PHRASE_GAP, SHORTEST) {
        if loud(&level, x as f32, z as f32) >= loud(&a.level[0], x as f32, z as f32) - 6.0 {
            lead[x..z].fill(1.0);
        }
    }
    let line = swells(&shape(0.97, VOICE_DECADE, VOICE_SOFT), 2, 45.0).into_iter().map(|v| VOICE_TOP * v).collect();
    let hum = swells(&shape(0.9, HUM_DECADE, HUM_SOFT), 4, 70.0);
    Voice { level, sure, lead: smooth(&lead, 10), line, hum }
}

fn syllables(spoken: &[Note], voice: &Voice, separated: bool) -> Vec<Event> {
    let last = voice.level.len();
    let part = |c: &[f32], from: usize, to: usize| mean(&c[from.min(last)..to.min(last)]);
    let mut kept: Vec<Event> = Vec::new();
    for n in spoken {
        let k = ((n.ms / FRAME_MS).round() as usize).min(last - 1);
        let rise = part(&voice.level, k + 4, k + 13) - part(&voice.level, k.saturating_sub(8), k.saturating_sub(1));
        let sung = voice.sure[k..(k + 8).min(last)].iter().any(|&v| v);
        if !sung || (rise < NEW_SYLLABLE.0 && n.sure < NEW_SYLLABLE.1) {
            continue;
        }
        let opens = top(&voice.line[k.saturating_sub(30)..k.saturating_sub(6)]) < 0.05;
        let around = top(&voice.line[k..(k + 14).min(last)]);
        let strength = (STAND_OUT * around * if opens { 1.15 } else { 1.0 }).clamp(0.2, 0.8);
        let (sharpness, decay_ms) = if separated {
            let real = if n.decay.is_finite() { n.decay } else { 150.0 };
            (scale(n.sharp, TONE[VOCAL], (0.35, 0.65)), scale(real.max(1.0).ln(), (REAL_DECAY[VOCAL].0.ln(), REAL_DECAY[VOCAL].1.ln()), (30.0, 60.0)))
        } else {
            (0.5, 45.0)
        };
        let e = Event { t_ms: n.ms.round() as u32, kind: Kind::VocalOnly, strength, sharpness, decay_ms };
        match kept.last_mut().filter(|l| (e.t_ms.saturating_sub(l.t_ms) as f32) < SYLLABLE_MS) {
            Some(l) => {
                if e.strength > CLEARLY * l.strength {
                    *l = e;
                }
            }
            None => kept.push(e),
        }
    }
    kept
}

fn line_shape(level: &[f32], mood: &Mood, starts: &[f32], open: f32, bare: &[f32]) -> Vec<f32> {
    let own = 0.5 * percentile(level, 0.95).clamp(-16.0, 0.0);
    let raw: Vec<f32> = level
        .iter()
        .zip(&mood.reference)
        .map(|(&v, r)| {
            let near = v - r - own;
            if v < AUDIBLE_DB || near < LINE_DB { 0.0 } else { 10f32.powf(near.min(0.0) / 42.0) }
        })
        .collect();
    let flow = smooth(&smooth(&raw, 4), 4);
    let mut held = 0f32;
    let (mut next, mut since) = (0usize, f32::MIN);
    (0..level.len())
        .map(|k| {
            held += if raw[k] > held { 0.6 } else { 0.25 } * (raw[k] - held);
            let t = k as f32 * FRAME_MS;
            while next < starts.len() && starts[next] <= t {
                since = starts[next];
                next += 1;
            }
            let age = t - since;
            let rest = 0.78 + (open - 0.78) * bare[k];
            let shape = rest + (1.0 - rest) * (-(age - 60.0).max(0.0) / 200.0).exp() * (age / (60.0 - 50.0 * bare[k])).clamp(0.0, 1.0);
            let dip = if next < starts.len() && starts[next] - t < 40.0 && age > 90.0 { 1.0 - 0.55 * bare[k] } else { 1.0 };
            (flow[k] + (held - flow[k]) * bare[k]) * shape * dip
        })
        .collect()
}

fn with_sub(a: &Audio, notes: &[Note], voice: &Voice) -> Vec<f32> {
    let low: Vec<f32> = frame_energy(&a.hit[0], a.frames).iter().map(|v| db(*v / a.reference).max(-80.0)).collect();
    let low = smooth(&low, 10);
    let sung = smooth(&voice.level, 10);
    let mut kicks = vec![false; a.frames];
    for n in notes.iter().filter(|n| n.class == KICK || n.class == TOM) {
        let k = (n.ms / FRAME_MS) as usize;
        kicks[k.saturating_sub(70).min(a.frames)..(k + 90).min(a.frames)].fill(true);
    }
    let deep = |k: usize| !kicks[k] && low[k] > SUB_DB && low[k] > a.mix[k] - 6.0 && low[k] > sung[k] + 4.0;
    let steady = spans(&(0..a.frames).filter(|&k| deep(k)).collect::<Vec<usize>>(), 5, 30);
    let mut bass = a.level[0].clone();
    for (x, z) in steady {
        (x..z).for_each(|k| bass[k] = bass[k].max(low[k] - SUB_LESS));
    }
    bass
}

fn pulses(notes: &[Note], g: &Grid, class: usize) -> Vec<f32> {
    let own: Vec<f32> = notes.iter().filter(|n| n.class == class).map(|n| n.ms).collect();
    let mut out: Vec<f32> = Vec::new();
    let mut next = 0;
    for (t, trust) in g.beats.iter().map(|t| t * FRAME_MS).zip(&g.trust) {
        while next < own.len() && own[next] <= t + 150.0 {
            out.push(own[next]);
            next += 1;
        }
        if *trust > 0.5 && out.last().is_none_or(|l| t - l > 700.0) {
            out.push(t);
        }
    }
    out.extend(&own[next..]);
    out
}

#[allow(clippy::too_many_arguments)]
fn weave(parts: &[Section], notes: &[Note], events: &[Event], rolls: &[Roll], g: &Grid, a: &Audio, mood: &Mood, voice: &Voice, separated: bool, duration_ms: u32) -> Vec<Texture> {
    let frames = a.frames;
    let bare: Vec<f32> = (0..frames).map(|k| parts[section_at(parts, k as f32 * FRAME_MS)].bare).collect();
    let bass = if separated { a.level[0].clone() } else { with_sub(a, notes, voice) };
    let shape = [0, 1].map(|i| line_shape([&bass, &a.level[2]][i], mood, &pulses(notes, g, BASS + 2 * i), LINE_REST[i], &bare));
    let felt = [0, 1].map(|i| smooth(&shape[i], 6));
    let usual = [0, 1].map(|i| smooth(&shape[i], 40));
    let body: Vec<f32> = smooth(&a.mix.iter().map(|&v| power(v)).collect::<Vec<f32>>(), 12).into_iter().map(db).collect();
    let mut swell = vec![0f32; frames];
    for e in events.iter().filter(|e| e.kind == Kind::VocalOnly) {
        let from = (e.t_ms as f32 - 50.0).max(0.0);
        for (k, s) in swell.iter_mut().enumerate().skip((from / FRAME_MS) as usize).take(70) {
            let age = k as f32 * FRAME_MS - from;
            *s = s.max(smoothstep(age, 0.0, 110.0) * (-(age - 110.0).max(0.0) / 250.0).exp());
        }
    }
    let open = smooth(&bare, 20);
    let sung = smooth(&voice.hum.iter().map(|&v| if v > 0.0 { 1.0 } else { 0.0 }).collect::<Vec<f32>>(), 40);
    let step = |k: usize| 1.0 - (1.0 - mood.steps[section_at(parts, k as f32 * FRAME_MS)].powf(0.25)) * smoothstep(voice.hum[k], HUM_SOFT, 0.8);
    let hum: Vec<f32> = (0..frames).map(|k| voice.hum[k] * step(k) * (HUM.0 + (HUM.1 - HUM.0) * open[k]) * (1.0 - SWELL * open[k] * (1.0 - swell[k]))).collect();
    let mut out = [vec![0f32; frames], vec![0f32; frames]];
    let mut tone = vec![-1f32; frames];
    for k in 0..frames {
        let s = &parts[section_at(parts, k as f32 * FRAME_MS)];
        let light = if s.keep[HAT] > 0 { 0.75 } else { 1.0 };
        let alone = 1.0 + ALONE * (1.0 - 2.0 * sung[k]).max(0.0) * smoothstep(a.mix[k].max(body[k]), -14.0, -6.0);
        let mut left = 1f32;
        let mut first = 0f32;
        for (place, i) in s.order.iter().filter(|&&j| j != 1).map(|&j| j / 2).enumerate() {
            let v = shape[i][k] * LINE_TOP[i] * light * (0.65 + 0.7 * s.bare) * mood.gain[k] * alone;
            out[i][k] = if place == 0 { v } else { v * left + v.min(0.5 * first) * (1.0 - left) };
            first = out[i][k];
            left *= 1.0 - smoothstep(felt[i][k], 0.15, 0.45);
        }
        let beside = BESIDE * hum[k];
        for line in out.iter_mut() {
            line[k] += voice.lead[k] * (line[k].min(beside) - line[k]);
        }
        let first = out[0][k].max(out[1][k]).max(hum[k]);
        let heard = body[k].min(a.mix[k] + 14.0);
        let floor = LINE_FLOOR * smoothstep(heard, FADE_DB.0, FADE_DB.1);
        let alive = floor.max(0.24 * 10f32.powf((a.mix[k] - mood.reference[k]).min(0.0) / 42.0) * mood.gain[k] * left);
        let alive = alive + voice.lead[k] * (alive.min(beside.max(floor)) - alive);
        let ground = if heard < AUDIBLE_DB { 0.0 } else { alive * smoothstep(heard - mood.reference[k], -38.0, -24.0) };
        if first < ground {
            let i = if out[1][k] > out[0][k] || (out[1][k] == out[0][k] && s.order.iter().position(|&j| j == 2) < s.order.iter().position(|&j| j == 0)) { 1 } else { 0 };
            out[i][k] = out[i][k].max(1.18 * ground * (shape[i][k] / usual[i][k].max(1e-3)).clamp(0.86, 1.4));
        }
    }
    let mut breath = vec![1f32; frames];
    for e in events.iter().filter(|e| !matches!(e.kind, Kind::VocalOnly | Kind::Hat)) {
        let t = e.t_ms as f32;
        let depth = if matches!(e.kind, Kind::Kick | Kind::Snare | Kind::Other) { BREATH } else { BREATH * smoothstep(bare[((t / FRAME_MS) as usize).min(frames - 1)], 0.85, 1.0) };
        for k in ((t - BREATH_MS - 60.0).max(0.0) / FRAME_MS) as usize..((t / FRAME_MS) as usize + 1).min(frames) {
            breath[k] = breath[k].min(1.0 - depth * smoothstep(k as f32 * FRAME_MS, t - BREATH_MS - 60.0, t - BREATH_MS));
        }
    }
    for line in out.iter_mut() {
        line.iter_mut().zip(&breath).for_each(|(v, b)| *v *= b);
    }
    let mut paint = |t: f32, v: f32, sharp: f32| {
        let k = (t / FRAME_MS).round() as usize;
        if k < frames && v > out[1][k] {
            out[1][k] = v;
            tone[k] = sharp;
        }
    };
    for r in rolls {
        let (from, to) = (r.hits[0], r.hits[r.hits.len() - 1]);
        let high = (0.6 + r.loud / 40.0).clamp(0.3, 0.6);
        let mut i = 0;
        let mut t = from;
        while t < to {
            while r.hits[i + 1] <= t {
                i += 1;
            }
            let ripple = 0.65 + 0.35 * (1.0 - (t - r.hits[i]) / (r.hits[i + 1] - r.hits[i]));
            paint(t, high * (0.5 + 0.5 * (t - from) / (to - from)) * ripple, 0.6);
            t += FRAME_MS;
        }
    }
    let crash = percentile(&notes.iter().filter(|n| n.class == HAT).map(|n| n.loud).collect::<Vec<f32>>(), 0.7);
    for s in parts.iter().skip(1) {
        let near = &notes[notes.partition_point(|n| n.ms < s.a - 120.0)..];
        if let Some(n) = near.iter().take_while(|n| n.ms < s.a + 120.0).find(|n| n.class == HAT && n.loud >= crash && n.decay > 250.0) {
            for i in 0..60 {
                let u = i as f32 * FRAME_MS;
                paint(n.ms + u, 0.34 * (1.0 - u / 600.0), 0.8);
            }
        }
    }
    let step = STEP_MS.max((duration_ms as f32 / MAX_POINTS).ceil());
    let count = (duration_ms as f32 / step) as usize + 1;
    let [bass, melody] = &out;
    [(LAYER_BASS, bass, 0, 15), (LAYER_VOCAL, &hum, 1, 100), (LAYER_MELODY, melody, 2, 15), (LAYER_VOICE, &voice.line, 1, 100)]
        .into_iter()
        .filter(|(layer, line, ..)| *layer == LAYER_VOICE || top(line) > 0.0)
        .map(|(layer, curve, j, half)| {
            let line = smooth(&a.line[j], half);
            let bright = smooth(&a.bright[j], half);
            let (lo, hi) = LINE_SHARP[j];
            let every = if top(curve) > 0.0 { 1 } else { (1000.0 / step).ceil() as usize };
            let points = (0..count)
                .step_by(every)
                .map(|i| {
                    let t = i as f32 * step;
                    let k = ((t / FRAME_MS) as usize).min(frames - 1);
                    let f = (t / FRAME_MS - k as f32).min(1.0);
                    let m = (t as usize).min(line.len() - 1);
                    let sharp = if j == 1 && !separated {
                        0.5 * (lo + hi)
                    } else if j == 2 && tone[k] >= 0.0 {
                        tone[k]
                    } else {
                        lo + (hi - lo) * (bright[m] / line[m].max(1e-12)).clamp(0.0, 1.0).sqrt()
                    };
                    (t as u32, curve[k] + (curve[(k + 1).min(frames - 1)] - curve[k]) * f, sharp)
                })
                .collect();
            Texture { layer, points }
        })
        .collect()
}

pub struct Plan {
    pub timeline: Timeline,
    pub beats: Vec<(f32, u8)>,
    pub sections: Vec<(f32, f32, [u8; CLASSES], [usize; 3])>,
}

pub fn compose(act: &[f32], src: &Sources, sr: u32, source: u8) -> Plan {
    let duration_ms = (src.drums.len() as u64 * 1000 / sr.max(1) as u64) as u32;
    let nothing = || Plan { timeline: Timeline { duration_ms, source, events: Vec::new(), textures: Vec::new() }, beats: Vec::new(), sections: Vec::new() };
    if sr < 8000 || duration_ms < 50 {
        return nothing();
    }
    let frames = (duration_ms as f32 / FRAME_MS) as usize + 1;
    let width = WIDTHS.into_iter().filter(|w| act.len() % w == 0).min_by_key(|w| (act.len() / w).abs_diff(frames)).unwrap_or(CH);
    let curves: Vec<Vec<f32>> = (0..width)
        .map(|c| (0..frames).map(|k| act.get(k * width + c).copied().filter(|v| v.is_finite()).unwrap_or(0.0).clamp(0.0, 1.0)).collect())
        .collect();
    let audio = listen(&curves, src, sr, frames);
    if audio.reference < 1e-9 {
        return nothing();
    }
    let g = grid(&curves);
    let near = similar_bars(&g, &curves);
    let mut notes = decode(&curves, &g, &near);
    let mut spoken: Vec<Note> = notes.iter().filter(|n| n.class == VOCAL).cloned().collect();
    notes.iter_mut().for_each(|n| measure(n, &audio));
    if src.separated {
        spoken.iter_mut().for_each(|n| measure(n, &audio));
    }
    spoken.sort_by(|a, b| a.ms.partial_cmp(&b.ms).unwrap());
    complete(&mut notes, &g, &near, &audio);
    believe(&mut notes);
    for c in 0..CLASSES {
        let usual = percentile(&notes.iter().filter(|n| n.class == c).map(|n| n.decay).collect::<Vec<f32>>(), 0.5);
        for n in notes.iter_mut().filter(|n| n.class == c && !n.decay.is_finite()) {
            n.decay = if usual > 0.0 { usual } else { 150.0 };
        }
    }
    notes.retain(|n| audio.mix[((n.ms / FRAME_MS) as usize + 2).min(frames - 1)] > AUDIBLE_DB);
    notes.sort_by(|a, b| a.ms.partial_cmp(&b.ms).unwrap().then(a.class.cmp(&b.class)));
    let mut parts = sections(&g, &audio, &notes);
    bursts(&mut notes);
    let rolls = rolls(&mut notes);
    arrange(&mut parts, &mut notes, &audio);
    let mood = mood(&audio, &g, &parts, &notes);
    let presence: Vec<f32> = curves[PRESENCE].iter().zip(&audio.level[1]).map(|(&p, &v)| if src.separated { p.max(smoothstep(v, -26.0, -14.0)) } else { p }).collect();
    let presence = smooth(&presence, if audio.apart { 25 } else { 4 });
    let drums: Vec<f32> = notes.iter().filter(|n| matches!(n.class, KICK | SNARE | TOM)).map(|n| n.ms).collect();
    let hear = |level: &[f32]| listen_to_voice(&audio, level, &presence, &drums, src.separated);
    let voice = hear(&audio.voice);
    let mut events = perform(&parts, &notes, &g, &mood, src.separated);
    events.extend(syllables(&spoken, &voice, src.separated));
    events.sort_by_key(|e| e.t_ms);
    let voice = audio.better.as_deref().map_or(voice, hear);
    let textures = weave(&parts, &notes, &events, &rolls, &g, &audio, &mood, &voice, src.separated, duration_ms);
    Plan {
        timeline: Timeline { duration_ms, source, events, textures },
        beats: g.beats.iter().zip(&g.pos).map(|(t, p)| (t * FRAME_MS, *p)).collect(),
        sections: parts.iter().map(|s| (s.a, s.z, s.keep, s.order)).collect(),
    }
}

pub fn design(act: &[f32], src: &Sources, sr: u32, source: u8) -> Timeline {
    compose(act, src, sr, source).timeline
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::transient::{SOURCE_DEVICE, SOURCE_PC};

    const SR: u32 = 22_050;

    struct Song {
        act: Vec<f32>,
        stems: [Vec<f32>; 4],
        frames: usize,
        seed: u64,
    }

    impl Song {
        fn new(secs: f32) -> Song {
            let len = (secs * SR as f32) as usize;
            let frames = len / 220 + 1;
            Song { act: vec![0.0; frames * CH], stems: std::array::from_fn(|_| vec![0.0; len]), frames, seed: 0x2545F4914F6CDD1D }
        }

        fn noise(&mut self) -> f32 {
            self.seed ^= self.seed << 13;
            self.seed ^= self.seed >> 7;
            self.seed ^= self.seed << 17;
            (self.seed >> 40) as f32 / (1u64 << 23) as f32 - 1.0
        }

        fn mark(&mut self, class: usize, secs: f32, height: f32) {
            let k = (secs * 22050.0 / HOP).round() as i64;
            for (d, w) in [(-1, 0.5), (0, 1.0), (1, 0.5)] {
                if k + d >= 0 && ((k + d) as usize) < self.frames {
                    let v = &mut self.act[(k + d) as usize * CH + class];
                    *v = v.max(height * w);
                }
            }
        }

        fn sound(&mut self, stem: usize, secs: f32, length: f32, amp: f32, decay: f32, wave: impl Fn(f32, f32) -> f32) {
            let from = (secs * SR as f32) as usize;
            for i in 0..(length * SR as f32) as usize {
                let n = self.noise();
                if let Some(x) = self.stems[stem].get_mut(from + i) {
                    let t = i as f32 / SR as f32;
                    *x += amp * (-t * decay).exp() * (t * 1000.0).min(1.0) * ((length - t) * 100.0).min(1.0) * wave(t, n);
                }
            }
        }

        fn kick(&mut self, secs: f32, amp: f32, height: f32) {
            self.sound(0, secs, 0.3, amp, 14.0, |t, _| (2.0 * std::f32::consts::PI * (55.0 * t + 2.0 * (1.0 - (-t * 40.0).exp()))).sin());
            self.mark(KICK, secs, height);
        }

        fn snare(&mut self, secs: f32, amp: f32, height: f32) {
            self.sound(0, secs, 0.2, amp, 25.0, |t, n| 0.6 * n + 0.4 * (2.0 * std::f32::consts::PI * 210.0 * t).sin());
            self.mark(SNARE, secs, height);
        }

        fn tone(&mut self, stem: usize, secs: f32, length: f32, amp: f32, freq: f32) {
            self.sound(stem, secs, length, amp, 1.5, |t, _| (2.0 * std::f32::consts::PI * freq * t).sin() + 0.4 * (4.0 * std::f32::consts::PI * freq * t).sin());
        }

        fn beats(&mut self, from: f32, count: usize, period: f32) {
            for b in 0..count {
                self.mark(BEAT, from + b as f32 * period, 0.9);
                if b % 4 == 0 {
                    self.mark(DOWN, from + b as f32 * period, 0.9);
                }
            }
        }

        fn levels(&mut self) {
            let mix: Vec<f32> = (0..self.stems[0].len()).map(|i| self.stems.iter().map(|s| s[i]).sum()).collect();
            let level = |x: &[f32], k: usize| (mean(&x[(k * 220).saturating_sub(220).min(x.len())..(k * 220 + 220).min(x.len())].iter().map(|v| v * v).collect::<Vec<f32>>())).sqrt();
            let all: Vec<f32> = (0..self.frames).map(|k| level(&mix, k)).collect();
            let top = percentile(&all, 0.95).max(1e-9);
            for k in 0..self.frames {
                for s in 0..4 {
                    let v = level(&self.stems[s], k);
                    self.act[k * CH + 10 + s] = ((20.0 * (v / top).max(1e-9).log10() + 60.0) / 60.0).clamp(0.0, 1.0);
                }
                self.act[k * CH + PRESENCE] = if self.act[k * CH + 12] > 0.5 { 1.0 } else { 0.0 };
            }
        }

        fn plan(&mut self, separated: bool) -> Plan {
            self.levels();
            let mix: Vec<f32> = (0..self.stems[0].len()).map(|i| self.stems.iter().map(|s| s[i]).sum()).collect();
            let src = if separated {
                Sources { drums: &self.stems[0], bass: &self.stems[1], melody: &self.stems[2], other: &self.stems[3], separated }
            } else {
                Sources { drums: &mix, bass: &mix, melody: &mix, other: &mix, separated }
            };
            compose(&self.act, &src, SR, if separated { SOURCE_PC } else { SOURCE_DEVICE })
        }
    }

    fn has(t: &Timeline, kind: Kind, secs: f32, within: f32) -> bool {
        t.events.iter().any(|e| e.kind == kind && (e.t_ms as f32 - secs * 1000.0).abs() <= within)
    }

    fn felt(t: &Timeline, ms: u32) -> f32 {
        let line = t.textures.iter().map(|x| x.points[(ms as usize / 10).min(x.points.len() - 1)].1).fold(0f32, f32::max);
        t.events.iter().filter(|e| ms >= e.t_ms && (ms - e.t_ms) as f32 <= e.decay_ms).map(|e| e.strength).fold(line, f32::max)
    }

    fn line(t: &Timeline, layer: u8) -> Vec<f32> {
        t.textures.iter().find(|x| x.layer == layer).expect("layer").points.iter().map(|p| p.1).collect()
    }

    fn rock(bars: usize) -> Song {
        let mut s = Song::new(bars as f32 * 2.0 + 1.0);
        s.beats(0.25, bars * 4, 0.5);
        for b in 0..bars {
            let t = 0.25 + b as f32 * 2.0;
            s.kick(t, 0.8, 0.9);
            s.kick(t + 1.25, 0.7, 0.9);
            s.snare(t + 0.5, 0.6, 0.9);
            s.snare(t + 1.5, 0.6, 0.9);
            s.tone(1, t, 0.9, 0.2, 55.0);
            s.tone(1, t + 1.0, 0.9, 0.2, 65.0);
            s.mark(BASS, t, 0.9);
            s.mark(BASS, t + 1.0, 0.9);
        }
        s
    }

    #[test]
    fn weak_repeat_is_played_and_lone_blip_is_not() {
        for separated in [true, false] {
            let mut s = rock(16);
            let weak = 0.25 + 9.0 * 2.0 + 1.25;
            let k = (weak * 22050.0 / HOP).round() as usize;
            (k - 1..=k + 1).for_each(|k| s.act[k * CH + KICK] *= 0.13);
            s.mark(KICK, 0.25 + 5.0 * 2.0 + 0.87, 0.5);
            s.mark(SNARE, 0.25 + 11.0 * 2.0 + 0.62, 0.55);
            let t = s.plan(separated).timeline;
            for b in 0..16 {
                let at = 0.25 + b as f32 * 2.0;
                assert!(has(&t, Kind::Kick, at, 12.0) && has(&t, Kind::Kick, at + 1.25, 12.0), "kick in bar {b}, separated {separated}");
                assert!(has(&t, Kind::Snare, at + 0.5, 12.0) && has(&t, Kind::Snare, at + 1.5, 12.0), "snare in bar {b}");
            }
            assert!(!has(&t, Kind::Kick, 11.12, 40.0) && !has(&t, Kind::Snare, 22.87, 40.0), "lone blip was played");
        }
    }

    #[test]
    fn a_missing_hit_in_a_pattern_is_completed_but_not_in_a_break() {
        let mut s = rock(16);
        for (bar, silent) in [(6usize, false), (12, true)] {
            for secs in [0.25 + bar as f32 * 2.0 + 0.5, 0.25 + bar as f32 * 2.0 + 1.5] {
                let k = (secs * 22050.0 / HOP).round() as usize;
                (k - 1..=k + 1).for_each(|k| s.act[k * CH + SNARE] = 0.0);
                if silent {
                    let from = (secs * SR as f32) as usize;
                    s.stems[0][from - 100..from + 5000].iter_mut().for_each(|v| *v = 0.0);
                }
            }
        }
        let t = s.plan(true).timeline;
        assert!(has(&t, Kind::Snare, 12.75, 12.0) && has(&t, Kind::Snare, 13.75, 12.0), "pattern has a hole");
        assert!(!has(&t, Kind::Snare, 24.75, 40.0) && !has(&t, Kind::Snare, 25.75, 40.0), "snare invented in a break");
    }

    #[test]
    fn fills_survive() {
        let mut s = rock(16);
        let start = 0.25 + 7.0 * 2.0 + 1.0;
        let hits: Vec<f32> = [0.12f32, 0.37, 0.62, 0.75, 0.87].iter().map(|d| start + d).collect();
        for &at in &hits {
            s.sound(0, at, 0.25, 0.7, 16.0, |t, _| (2.0 * std::f32::consts::PI * 130.0 * t).sin());
            s.mark(TOM, at, 0.8);
        }
        let t = s.plan(true).timeline;
        let played = hits.iter().filter(|&&at| t.events.iter().any(|e| (e.t_ms as f32 - at * 1000.0).abs() < 30.0)).count();
        assert_eq!(played, hits.len(), "fill hits played");
    }

    #[test]
    fn taps_land_on_the_attack() {
        let mut s = Song::new(34.0);
        s.beats(0.25, 64, 0.5);
        let mut truth = Vec::new();
        for b in 0..64 {
            let at = 0.25 + b as f32 * 0.5 + [0.0031f32, -0.0042, 0.0017, 0.0049][b % 4];
            let slip = [0.0f32, 0.01, -0.01, 0.0][(b / 3) % 4];
            if b % 2 == 0 { s.kick(at, 0.8, 0.0) } else { s.snare(at, 0.6, 0.0) }
            s.mark(if b % 2 == 0 { KICK } else { SNARE }, at + slip, 0.9);
            truth.push((at, if b % 2 == 0 { Kind::Kick } else { Kind::Snare }));
        }
        for separated in [true, false] {
            let t = s.plan(separated).timeline;
            for &(at, kind) in &truth {
                let e = t.events.iter().filter(|e| e.kind == kind).map(|e| e.t_ms as f32 - at * 1000.0).fold(f32::MAX, |a, x| if x.abs() < a.abs() { x } else { a });
                assert!(e.abs() <= 3.0, "{kind:?} at {at} is {e} ms off");
            }
        }
    }

    #[test]
    fn strength_follows_the_music() {
        let mut s = Song::new(66.0);
        s.beats(0.25, 128, 0.5);
        for b in 0..128 {
            let at = 0.25 + b as f32 * 0.5;
            let soft = b < 64;
            let amp = if soft { 0.15 } else { 0.8 };
            if b % 2 == 0 { s.kick(at, amp, 0.9) } else { s.snare(at, amp * 0.8, 0.9) }
            s.tone(3, at, 0.45, amp * 0.3, 330.0);
        }
        let t = s.plan(true).timeline;
        let part = |lo: u32, hi: u32| mean(&t.events.iter().filter(|e| e.kind == Kind::Kick && (lo..hi).contains(&e.t_ms)).map(|e| e.strength).collect::<Vec<f32>>());
        assert!(part(32_500, 64_000) > 1.4 * part(1000, 31_500), "verse {} chorus {}", part(1000, 31_500), part(32_500, 64_000));
        assert!(t.events.iter().all(|e| e.strength >= DRUM_FLOOR && e.strength <= 1.0 && e.decay_ms > 0.0));
    }

    #[test]
    fn fast_fill_is_played_stroke_by_stroke_and_lands_as_a_thud() {
        for separated in [true, false] {
            let mut s = rock(12);
            let from = 0.25 + 7.0 * 2.0 + 1.5;
            let strokes: Vec<f32> = (0..8).map(|i| from + 0.0625 * i as f32).collect();
            for &t in &strokes {
                s.snare(t, 0.35, 0.8);
            }
            let land = from + 0.5;
            let t = s.plan(separated).timeline;
            let hit = |secs: f32| t.events.iter().find(|e| matches!(e.kind, Kind::Kick | Kind::Snare | Kind::Other) && (e.t_ms as f32 - secs * 1000.0).abs() < 20.0);
            assert!(strokes.iter().all(|&x| hit(x).is_some()), "{separated}: a stroke is missing");
            let (last, tap) = (hit(land).expect("last stroke"), hit(strokes[3]).unwrap());
            assert!(last.strength > tap.strength && last.decay_ms > 2.0 * tap.decay_ms && last.sharpness < tap.sharpness, "{separated}: {last:?} after {tap:?}");
        }
    }

    #[test]
    fn very_fast_roll_is_a_swell_that_lands_as_a_thud() {
        let mut s = rock(12);
        let from = 0.25 + 7.0 * 2.0;
        for i in 0..12 {
            s.snare(from + 0.04 * i as f32, 0.35, 0.8);
        }
        let t = s.plan(false).timeline;
        let ms = |secs: f32| ((from + secs) * 1000.0) as u32;
        assert!(t.events.iter().filter(|e| e.t_ms > ms(0.05) && e.t_ms < ms(0.38)).count() == 0, "taps inside the roll");
        let level = |a: f32, b: f32| (ms(a)..ms(b)).step_by(10).map(|x| t.textures.iter().map(|l| l.points[(x as usize / 10).min(l.points.len() - 1)].1).fold(0f32, f32::max)).fold(0f32, f32::max);
        let more = |a: f32| level(a, a + 0.12) - level(a - 2.0, a - 1.88);
        assert!(more(0.3) > 0.05 && more(0.3) > more(0.02), "no swell: {} then {}", more(0.02), more(0.3));
        let last = t.events.iter().find(|e| e.kind == Kind::Snare && e.t_ms.abs_diff(ms(0.5)) < 20).expect("the stroke after the roll");
        let usual = t.events.iter().find(|e| e.kind == Kind::Snare && e.t_ms.abs_diff(ms(0.5) + 2000) < 20).expect("a snare");
        assert!(last.decay_ms > 1.2 * usual.decay_ms && last.strength >= usual.strength, "{last:?} against {usual:?}");
    }

    #[test]
    fn loud_drums_are_long_thuds_and_soft_ones_short_clicks() {
        for columns in [CH, 19] {
            let mut s = rock(16);
            for b in 0..16 {
                s.kick(0.25 + b as f32 * 2.0 + 0.75, 0.16, 0.9);
            }
            s.plan(false);
            if columns == 19 {
                let mut wide = Vec::with_capacity(s.frames * 19);
                for k in 0..s.frames {
                    wide.extend_from_slice(&s.act[k * CH..(k + 1) * CH]);
                    let soft = (k as f32 * FRAME_MS / 1000.0 - 1.0).rem_euclid(2.0);
                    let kick = if soft < 0.1 || soft > 1.9 { 0.45 } else { 0.75 };
                    wide.extend([0.0, kick, 0.7, 0.3, 0.3]);
                }
                s.act = wide;
            }
            let mix: Vec<f32> = (0..s.stems[0].len()).map(|i| s.stems.iter().map(|x| x[i]).sum()).collect();
            let t = compose(&s.act, &Sources { drums: &mix, bass: &mix, melody: &mix, other: &mix, separated: false }, SR, SOURCE_DEVICE).timeline;
            let of = |offset: f32| -> [f32; 3] {
                let hits: Vec<&Event> = t.events.iter().filter(|e| e.kind == Kind::Kick && ((e.t_ms as f32 / 1000.0 - 0.25 - offset).rem_euclid(2.0) - 1.0).abs() > 0.98).collect();
                assert!(hits.len() > 8, "{columns}: {} kicks at {offset}", hits.len());
                [|e: &Event| e.strength, |e: &Event| e.decay_ms, |e: &Event| e.sharpness].map(|f| hits.iter().map(|e| f(e)).sum::<f32>() / hits.len() as f32)
            };
            let (loud, soft) = (of(0.0), of(0.75));
            assert!(loud[0] > 1.5 * soft[0] && loud[1] > 2.0 * soft[1] && loud[2] < soft[2], "{columns}: loud {loud:?} soft {soft:?}");
        }
    }

    #[test]
    fn dense_kicks_thin_out_evenly() {
        let mut s = Song::new(34.0);
        s.beats(0.25, 96, 1.0 / 3.0);
        for i in 0..384 {
            s.kick(0.25 + i as f32 / 12.0, 0.6, 0.9);
        }
        let t = s.plan(true).timeline;
        let kicks: Vec<u32> = t.events.iter().filter(|e| e.kind == Kind::Kick && e.t_ms > 1000 && e.t_ms < 31_000).map(|e| e.t_ms).collect();
        let gaps: Vec<i64> = kicks.windows(2).map(|w| w[1] as i64 - w[0] as i64).collect();
        let usual = percentile(&gaps.iter().map(|&g| g as f32).collect::<Vec<f32>>(), 0.5);
        assert!(usual >= 150.0, "still {usual} ms apart");
        assert!(gaps.iter().all(|&g| (g as f32 - usual).abs() < 25.0), "uneven gaps {gaps:?}");
    }

    #[test]
    fn something_is_felt_while_music_plays_and_nothing_in_silence() {
        let mut s = Song::new(40.0);
        for i in 0..30 {
            let at = if i < 15 { i as f32 * 1.1 } else { 6.0 + i as f32 * 1.1 };
            s.tone(3, at, 1.6, if i % 7 < 3 { 0.08 } else { 0.3 }, 220.0 + 20.0 * (i % 5) as f32);
            s.mark(INST, at, 0.8);
        }
        for separated in [true, false] {
            let t = s.plan(separated).timeline;
            let mut hole = 0;
            for ms in (300..16_000).chain(23_000..38_000).step_by(10) {
                hole = if felt(&t, ms) < 0.1 { hole + 10 } else { 0 };
                assert!(hole <= 400, "nothing felt at {ms}");
            }
            assert!((17_800..22_300).step_by(10).all(|ms| felt(&t, ms) < 0.02), "vibration in silence");
            assert!(t.events.iter().filter(|e| e.kind == Kind::Instrument).count() >= 24, "notes are not tapped");
        }
    }

    #[test]
    fn a_cappella_speaks_with_the_voice() {
        let mut s = Song::new(20.0);
        for i in 0..36 {
            let at = 0.5 + i as f32 * 0.5 + 0.07 * (i % 3) as f32;
            s.tone(2, at, 0.4, 0.3, 200.0 + 15.0 * (i % 6) as f32);
            s.mark(VOCAL, at, 0.8);
        }
        let t = s.plan(true).timeline;
        assert!(t.events.len() >= 30 && t.events.iter().all(|e| e.kind == Kind::VocalOnly), "{} events", t.events.len());
        for layer in [LAYER_VOCAL, LAYER_VOICE] {
            assert!(line(&t, layer).iter().filter(|&&v| v > 0.15).count() > 900, "layer {layer}");
        }
    }

    #[test]
    fn every_syllable_is_written_and_none_without_a_voice() {
        for separated in [true, false] {
            let mut s = rock(16);
            let sung: Vec<f32> = (0..40).map(|i| 8.33 + i as f32 * 0.37 + 0.05 * (i % 3) as f32).collect();
            for (i, &at) in sung.iter().enumerate() {
                s.tone(2, at, 0.3, 0.35, 260.0 + 20.0 * (i % 5) as f32);
                s.mark(VOCAL, at, 0.6);
            }
            s.mark(VOCAL, 28.4, 0.6);
            let t = s.plan(separated).timeline;
            assert!(t.events.iter().all(|e| e.kind != Kind::Vocal), "vocal tap");
            let voice: Vec<&Event> = t.events.iter().filter(|e| e.kind == Kind::VocalOnly).collect();
            let found = sung.iter().filter(|&&at| voice.iter().any(|e| (e.t_ms as f32 - at * 1000.0).abs() < 40.0)).count();
            assert!(found >= 38, "{found}/40 syllables, separated {separated}");
            assert!(voice.iter().all(|e| (8000..24_000).contains(&e.t_ms)), "syllable without a voice");
            assert!(voice.iter().all(|e| e.strength >= 0.2 && e.strength <= 0.8));
            for layer in [LAYER_VOCAL, LAYER_VOICE] {
                let line = line(&t, layer);
                assert!(line[..750].iter().chain(&line[2500..]).all(|&v| v == 0.0), "layer {layer} without a voice");
            }
        }
    }

    #[test]
    fn a_held_note_is_a_steady_hum_that_no_beat_moves() {
        for separated in [true, false] {
            let mut s = rock(16);
            s.sound(2, 8.0, 16.0, 0.3, 0.0, |t, _| (2.0 * std::f32::consts::PI * 300.0 * t).sin());
            s.mark(VOCAL, 8.0, 0.7);
            for b in 0..16 {
                s.mark(VOCAL, 8.25 + b as f32, 0.5);
            }
            let t = s.plan(separated).timeline;
            assert_eq!(t.events.iter().filter(|e| e.kind == Kind::VocalOnly).count(), 1, "syllables from drum hits, separated {separated}");
            let (hum, voice) = (line(&t, LAYER_VOCAL), line(&t, LAYER_VOICE));
            for (held, share) in [(&hum[850..2350], 0.12), (&voice[850..2350], 0.12)] {
                let (high, low) = (top(held), held.iter().copied().fold(1.0, f32::min));
                assert!(high - low < share * high, "held note moves from {low} to {high}, separated {separated}");
            }
            assert!(top(&hum) <= HUM.1 + 0.001 && top(&hum) > 0.25 && top(&voice) > 0.45);
            let cross = |from: usize, to: usize, share: f32| (from..to).filter(|&i| hum[i] > 0.1 * top(&hum) && hum[i] < share * top(&hum)).count();
            assert!(cross(750, 900, 0.9) >= 7, "the hum starts with a hit");
            assert!(cross(2350, 2600, 0.9) >= 14, "the hum stops at once");
        }
    }

    #[test]
    fn a_separated_voice_drives_the_hum_and_leaves_the_beats_alone() {
        let mut s = rock(16);
        s.sound(2, 8.0, 8.0, 0.05, 0.0, |t, _| (2.0 * std::f32::consts::PI * 300.0 * t).sin());
        s.sound(2, 16.0, 8.0, 0.4, 0.0, |t, _| (2.0 * std::f32::consts::PI * 300.0 * t).sin());
        s.levels();
        (0..s.frames).for_each(|k| s.act[k * CH + 12] = 0.6);
        let mix: Vec<f32> = (0..s.stems[0].len()).map(|i| s.stems.iter().map(|x| x[i]).sum()).collect();
        let play = |voice: &[f32]| design(&s.act, &Sources { drums: &mix, bass: &mix, melody: voice, other: &mix, separated: false }, SR, SOURCE_DEVICE);
        let (alone, copy, apart) = (play(&mix), play(&mix.clone()), play(&s.stems[2]));
        assert_eq!(alone.to_bytes(), copy.to_bytes());
        let beats = |t: &Timeline| t.events.iter().filter(|e| e.kind != Kind::VocalOnly).map(|e| (e.t_ms, e.kind as u8, e.strength.to_bits(), e.sharpness.to_bits(), e.decay_ms.to_bits())).collect::<Vec<_>>();
        assert!(beats(&alone) == beats(&apart) && beats(&alone).len() > 60);
        let voice = line(&apart, LAYER_VOICE);
        assert!(top(&voice[1700..2300]) > 1.5 * top(&voice[900..1500]) && top(&voice[900..1500]) > 0.1, "the voice line does not follow the separated voice");
        assert!(voice[..750].iter().all(|&v| v == 0.0));
        assert!(play(&s.stems[2][..5000]).events.len() >= 60 && play(&[]).events.len() >= 60);
    }

    #[test]
    fn a_fifteenth_output_moves_the_hum_and_no_hit() {
        let mut s = rock(16);
        for i in 0..40 {
            s.tone(2, 8.0 + 0.4 * i as f32, 0.35, 0.35, 260.0);
            s.mark(VOCAL, 8.0 + 0.4 * i as f32, 0.6);
        }
        s.levels();
        let mix: Vec<f32> = (0..s.stems[0].len()).map(|i| s.stems.iter().map(|x| x[i]).sum()).collect();
        let wide = |level: &dyn Fn(usize) -> f32| (0..s.frames).flat_map(|k| s.act[k * CH..][..CH].iter().copied().chain([level(k)])).collect::<Vec<f32>>();
        let play = |act: &[f32], voice: &[f32]| design(act, &Sources { drums: &mix, bass: &mix, melody: voice, other: &mix, separated: false }, SR, SOURCE_DEVICE);
        let hits = |t: &Timeline| Timeline { duration_ms: 0, source: 0, events: t.events.clone(), textures: Vec::new() }.to_bytes();
        let same = wide(&|k| s.act[k * CH + 12]);
        let other = wide(&|k| if k < 1600 { 0.9 } else { 0.55 });
        let (narrow, copied, moved) = (play(&s.act, &mix), play(&same, &mix), play(&other, &mix));
        assert_eq!(narrow.to_bytes(), copied.to_bytes(), "15 outputs are not read like 14");
        assert!(hits(&narrow) == hits(&moved) && narrow.events.iter().any(|e| e.kind == Kind::VocalOnly) && narrow.events.len() > 60);
        for layer in [LAYER_VOCAL, LAYER_VOICE] {
            let (old, new) = (line(&narrow, layer), line(&moved, layer));
            assert!(mean(&old[1800..2200]) > 1.2 * mean(&new[1800..2200]) && mean(&new[1800..2200]) > 0.05, "layer {layer} does not follow the new level");
        }
        assert_eq!(play(&s.act, &s.stems[2]).to_bytes(), play(&other, &s.stems[2]).to_bytes(), "the separated voice comes first");
    }

    #[test]
    fn soft_singing_is_softer_than_loud_singing_but_still_there() {
        for separated in [true, false] {
            let mut s = rock(16);
            for (at, amp) in [(4.0, 0.4), (10.0, 0.13), (16.0, 0.04), (22.0, 0.4)] {
                s.sound(2, at, 4.0, amp, 0.0, |t, _| (2.0 * std::f32::consts::PI * 300.0 * t).sin());
            }
            let voice = line(&s.plan(separated).timeline, LAYER_VOICE);
            let held = |secs: f32| mean(&voice[(secs * 100.0) as usize + 100..(secs * 100.0) as usize + 300]);
            assert!(held(4.0) > 1.35 * held(10.0) && held(10.0) > 1.15 * held(16.0), "{} {} {}", held(4.0), held(10.0), held(16.0));
            assert!(held(16.0) >= VOICE_SOFT * VOICE_TOP - 0.01 && held(4.0) <= VOICE_TOP + 0.01);
        }
    }

    #[test]
    fn an_ending_fades_to_nothing() {
        for separated in [true, false] {
            let mut s = Song::new(40.0);
            s.sound(3, 0.0, 30.0, 0.3, 0.0, |t, _| (2.0 * std::f32::consts::PI * 220.0 * t).sin());
            s.sound(3, 30.0, 10.0, 0.3, 0.4, |t, _| (2.0 * std::f32::consts::PI * 220.0 * t).sin());
            let t = s.plan(separated).timeline;
            let (full, late, last) = (felt(&t, 25_000), felt(&t, 35_000), felt(&t, 39_500));
            assert!(full > 0.1 && late < 0.75 * full && last < 0.4 * full, "{full} {late} {last}, separated {separated}");
        }
    }

    #[test]
    fn lone_taps_go_and_slow_patterns_stay() {
        let tap = |secs: f32, kind: Kind| Event { t_ms: (secs * 1000.0) as u32, kind, strength: 0.5, sharpness: 0.5, decay_ms: 40.0 };
        let mut events: Vec<Event> = (0..20).map(|i| tap(i as f32 * 0.5, Kind::Kick)).collect();
        events.extend([tap(14.0, Kind::Instrument), tap(17.1, Kind::Bass), tap(19.0, Kind::Kick), tap(23.4, Kind::Instrument)]);
        events.extend((0..6).map(|i| tap(30.0 + 3.0 * i as f32, Kind::Bass)));
        let left = without_strays(events.clone());
        assert_eq!(left.iter().filter(|e| e.kind == Kind::Kick).count(), 21);
        assert_eq!(left.iter().filter(|e| e.kind == Kind::Bass).count(), 6);
        assert!(left.iter().all(|e| e.kind != Kind::Instrument));
        assert!(without_strays(Vec::new()).is_empty());
    }

    #[test]
    fn a_deep_sub_is_felt_and_a_low_voice_is_not_taken_for_one() {
        for (freq, amp, stem) in [(45.0, 0.3, 1), (100.0, 0.05, 2)] {
            let mut s = Song::new(30.0);
            s.sound(3, 0.0, 30.0, 0.05, 0.0, |t, _| (2.0 * std::f32::consts::PI * 700.0 * t).sin());
            s.sound(stem, 10.0, 10.0, amp, 0.0, |t, _| (2.0 * std::f32::consts::PI * freq * t).sin() + if stem == 2 { 1.4 * (6.0 * std::f32::consts::PI * freq * t).sin() } else { 0.0 });
            s.levels();
            (0..s.frames).for_each(|k| s.act[k * CH + 11] = 0.0);
            let mix: Vec<f32> = (0..s.stems[0].len()).map(|i| s.stems.iter().map(|x| x[i]).sum()).collect();
            let t = design(&s.act, &Sources { drums: &mix, bass: &mix, melody: &mix, other: &mix, separated: false }, SR, SOURCE_DEVICE);
            let bass = t.textures.iter().find(|x| x.layer == LAYER_BASS).map_or(0.0, |x| mean(&x.points[1200..1800].iter().map(|p| p.1).collect::<Vec<f32>>()));
            assert!(if stem == 1 { bass > 0.1 } else { bass < 0.05 }, "{freq} Hz: {bass}");
            assert!(t.events.iter().all(|e| e.kind != Kind::Bass));
        }
    }

    #[test]
    fn a_song_without_singing_has_an_empty_voice_layer() {
        for separated in [true, false] {
            let t = rock(8).plan(separated).timeline;
            assert!(line(&t, LAYER_VOICE).iter().all(|&v| v == 0.0));
            assert!(t.textures.iter().all(|x| x.layer != LAYER_VOCAL));
        }
    }

    #[test]
    fn drums_nobody_can_hear_make_no_backbone() {
        let mut s = Song::new(34.0);
        s.beats(0.25, 64, 0.5);
        for b in 0..64 {
            let at = 0.25 + b as f32 * 0.5;
            if b % 2 == 0 { s.kick(at, 0.004, 0.6) } else { s.snare(at, 0.004, 0.6) }
            s.tone(3, at, 0.45, 0.3, 330.0);
            s.mark(INST, at, 0.8);
        }
        let t = s.plan(true).timeline;
        assert!(!t.events.iter().any(|e| matches!(e.kind, Kind::Kick | Kind::Snare | Kind::Other)), "backbone from drums 30 dB under the music");
        assert!(t.events.iter().filter(|e| e.kind == Kind::Instrument).count() > 40);
    }

    #[test]
    fn a_layer_without_audible_attacks_is_not_tapped() {
        for separated in [true, false] {
            let mut s = Song::new(34.0);
            s.beats(0.25, 64, 0.5);
            s.sound(3, 0.0, 34.0, 0.3, 0.0, |t, _| (2.0 * std::f32::consts::PI * 330.0 * t).sin());
            for b in 0..64 {
                s.mark(INST, 0.25 + b as f32 * 0.5, 0.8);
            }
            let t = s.plan(separated).timeline;
            assert!(t.events.is_empty(), "{} taps on a steady tone", t.events.len());
            assert!((1000..33_000).step_by(10).all(|ms| felt(&t, ms) > 0.1), "the tone is not felt");
        }
    }

    #[test]
    fn loud_hits_are_stronger_and_kick_and_snare_differ() {
        for separated in [true, false] {
            let mut s = Song::new(66.0);
            s.beats(0.25, 128, 0.5);
            for b in 0..128 {
                let amp = if (b / 2) % 2 == 0 { 0.8 } else { 0.3 };
                let at = 0.25 + b as f32 * 0.5;
                if b % 2 == 0 { s.kick(at, amp, 0.9) } else { s.snare(at, amp, 0.9) }
            }
            let t = s.plan(separated).timeline;
            let of = |kind: Kind, loud: bool, f: fn(&Event) -> f32| {
                let v: Vec<f32> = t.events.iter().filter(|e| e.kind == kind && e.t_ms > 3000 && ((((e.t_ms as f32 - 250.0) / 500.0).round() as usize / 2) % 2 == 0) == loud).map(f).collect();
                mean(&v)
            };
            for kind in [Kind::Kick, Kind::Snare] {
                let (loud, soft) = (of(kind, true, |e| e.strength), of(kind, false, |e| e.strength));
                assert!(loud > 1.26 * soft, "{kind:?} loud {loud} soft {soft}, separated {separated}");
            }
            assert!(of(Kind::Snare, true, |e| e.sharpness) > of(Kind::Kick, true, |e| e.sharpness) + 0.3);
            assert!(of(Kind::Kick, true, |e| e.decay_ms) > 1.4 * of(Kind::Snare, true, |e| e.decay_ms));
        }
    }

    #[test]
    fn beats_follow_a_tempo_change() {
        let mut s = Song::new(40.0);
        s.beats(0.3, 40, 0.5);
        s.beats(20.3, 48, 0.4);
        let beats = s.plan(true).beats;
        let expected: Vec<f32> = (0..40).map(|b| 300.0 + b as f32 * 500.0).chain((0..48).map(|b| 20_300.0 + b as f32 * 400.0)).collect();
        assert!(beats.is_empty(), "silence has a plan");
        for i in 0..88 {
            let (a, d) = if i < 40 { (0.3 + i as f32 * 0.5, 0.5) } else { (20.3 + (i - 40) as f32 * 0.4, 0.4) };
            if d > 0.0 { s.kick(a, 0.6, 0.9) }
        }
        let beats = s.plan(true).beats;
        let found = expected.iter().filter(|&&e| beats.iter().any(|b| (b.0 - e).abs() < 25.0)).count();
        assert!(found >= 84, "{found}/88 beats");
        let downs = (0..10).filter(|&i| beats.iter().any(|b| b.1 == 0 && (b.0 - 300.0 - i as f32 * 2000.0).abs() < 25.0)).count();
        assert!(downs >= 9, "{downs}/10 downbeats");
    }

    #[test]
    fn odd_inputs_do_not_break_it() {
        for secs in [0.0f32, 0.001, 0.03, 0.06, 0.3, 1.0, 3.0] {
            for separated in [true, false] {
                let mut s = Song::new(secs);
                assert!(s.plan(separated).timeline.events.is_empty());
                if secs >= 0.3 {
                    s.kick(0.1, 0.8, 0.9);
                    assert_eq!(s.plan(separated).timeline.events.len(), 1, "{secs} s");
                }
            }
        }
        let mut s = rock(8);
        let good = s.plan(true);
        s.act.iter_mut().step_by(37).for_each(|v| *v = f32::NAN);
        s.stems[0][5000] = f32::NAN;
        s.stems[3][9000] = f32::INFINITY;
        let src = Sources { drums: &s.stems[0], bass: &s.stems[1], melody: &s.stems[2], other: &s.stems[3], separated: true };
        for act in [&s.act[..], &s.act[..CH * 100 + 5], &[]] {
            let t = design(act, &src, SR, SOURCE_PC);
            assert!(t.events.iter().all(|e| e.strength.is_finite() && e.sharpness.is_finite() && e.decay_ms.is_finite()));
            assert!(t.textures.iter().all(|x| x.points.iter().all(|p| p.1.is_finite() && p.2.is_finite())));
        }
        assert_eq!(rock(8).plan(true).timeline.to_bytes(), good.timeline.to_bytes());
    }

    #[test]
    fn noise_gives_no_taps() {
        let mut s = Song::new(20.0);
        s.sound(0, 0.0, 20.0, 0.2, 0.0, |_, n| n);
        for k in 0..s.frames {
            for c in 0..CLASSES {
                s.act[k * CH + c] = 0.12 + 0.12 * s.noise();
            }
        }
        for separated in [true, false] {
            let t = s.plan(separated).timeline;
            assert!(t.events.len() <= 4, "{} taps from noise", t.events.len());
        }
    }
}
