use crate::transient::{Event, Kind, Timeline, LAYER_BASS, LAYER_MELODY, LAYER_VOCAL, LAYER_VOICE};
use std::f32::consts::PI;
use std::f64::consts::TAU;

const TAIL_MS: usize = 2000;
const GUESS_F0: f32 = 175.0;
const GUESS_Q: f32 = 8.0;
const STEADY_MAKEUP: f32 = 1.3;
const CURVE: f32 = 1.5;
const WEAK_INTENSITY: f32 = 0.3;
const WEAK_LEVEL: f32 = 0.11;
const WEAK_LEVEL_UNKNOWN: f32 = 0.16;
const TAP_FLOOR: f32 = 0.28;
const LIGHT: f32 = 0.6;
const ROUND_RISE_MS: f32 = 30.0;
const CRISP_RISE_MS: f32 = 10.0;
const EARLY_MS: f32 = 7.0;
const SCALE: f32 = 0.85;
const PUSH: f32 = 0.75;
const PUSH_HARDER: f32 = 0.15;
const PEAK: f32 = 0.34;
const PEAK_BY_Q: f32 = 0.4;
const TILT: f32 = 0.26;
const EDGE_ROUND_MS: f32 = 10.0;
const EDGE_SOFT_MS: f32 = 14.0;
const BODY_FROM: f32 = 0.65;
const BODY_OVER: f32 = 1.25;
const BODY_CRISP_MS: f32 = 10.0;
const BODY_ROUND_MS: f32 = 115.0;
const BODY_SAG: f32 = 0.15;
const LONGEST_MS: f32 = 100.0;
const RING_Q: f32 = 16.0;
const DIP: f32 = 0.18;
const LEAD_MS: usize = 25;
const LEAD_LEVEL: f32 = 0.12;
const GAP_MS: usize = 25;
const BEATS_DOWN_DB: f32 = 7.5;
const BEATS_UP_DB: f32 = 3.5;
const VOCALS_UP_DB: f32 = 6.5;
const BRAKE: f32 = 0.4;
const DRIVE_EDGE_MS: usize = 7;
const HOLD_MS: f32 = 3.0;
const RELEASE_MS: f32 = 90.0;
const TAP_SLOPE: f32 = 0.33;
const SUNG_PEAK: f32 = 1.55;
const SUNG_SLOPE: f32 = 0.55;
const UNDER_PEAK: f32 = 1.15;
const UNDER_SLOPE: f32 = 0.3;
const HUM_IN_MIX: f32 = 0.72;
const HUM_IN_MIX_KNOWN: f32 = 0.95;
const STAND_OUT: f32 = 1.2;
const UNDER_TAP: f32 = 0.5;
const GRAIN_DEPTH: f32 = 0.15;
const GRAIN_LOW_HZ: f32 = 26.0;
const GRAIN_HIGH_HZ: f32 = 44.0;
const HUM_KNOWN: f32 = 0.85;
const HUM_EDGE_MS: usize = 90;
const HUM_UNDER_TAP: f32 = 0.3;
const HUM_REACH_MS: usize = 300;
const HUM_STEP_MS: usize = 240;
const BEAT_REACH_MS: usize = 1200;
const BEAT_STEP_MS: usize = 600;
const SWELL_FALL: f32 = 3.0;

#[derive(Clone, Copy, Debug, PartialEq)]
pub enum Mode {
    Full,
    Vocals,
    Beats,
}

#[derive(Clone, Copy, Debug)]
pub struct Mix {
    pub mode: Mode,
    pub strength: f32,
    pub beats: f32,
    pub vocals: f32,
}

impl Mix {
    fn clamped(&self) -> Mix {
        Mix { strength: self.strength.clamp(0.0, 1.0), beats: self.beats.clamp(0.0, 1.0), vocals: self.vocals.clamp(0.0, 1.0), ..*self }
    }
}

fn above(slider: f32) -> f32 {
    (2.0 * slider - 1.0).max(0.0)
}

fn below(slider: f32) -> f32 {
    (1.0 - 2.0 * slider).max(0.0)
}

fn beats_gain(mix: &Mix) -> f32 {
    10f32.powf(-below(mix.beats) * BEATS_DOWN_DB / 20.0)
}

fn vocals_gain(mix: &Mix) -> f32 {
    (2.0 * mix.vocals).min(1.0) * 10f32.powf(above(mix.vocals) * VOCALS_UP_DB / 20.0)
}

#[derive(Clone, Copy, Debug)]
pub struct Motor {
    pub f0: f32,
    pub q: f32,
}

struct Plan {
    f0: f32,
    makeup: f32,
    hum: f32,
    hum_in_mix: f32,
    quieter: f32,
    weak: f32,
    tau_ms: f32,
    ring_ms: f32,
    cap: f32,
    brake: f32,
    push: f32,
}

impl Plan {
    fn new(m: &Motor) -> Plan {
        let known = (60.0..=400.0).contains(&m.f0);
        let tuned = known && (1.0..=60.0).contains(&m.q);
        let f0 = if known { m.f0 } else { GUESS_F0 };
        let q = if tuned { m.q } else { GUESS_Q };
        let (makeup, hum) = if known { (1.0, HUM_KNOWN) } else { (STEADY_MAKEUP, STEADY_MAKEUP) };
        let tau = |q: f32, f0: f32| 1000.0 * q / (PI * f0);
        let cap = PEAK * (tau(GUESS_Q, GUESS_F0) / tau(q, f0)).powf(PEAK_BY_Q).min(1.15) * (GUESS_F0 / f0).min(1.0).powi(2);
        let quieter = (cap / PEAK).min(1.0).sqrt();
        Plan {
            f0,
            makeup,
            hum,
            hum_in_mix: if known && !tuned { HUM_IN_MIX_KNOWN } else { HUM_IN_MIX } * quieter,
            quieter,
            weak: if tuned { WEAK_LEVEL } else { WEAK_LEVEL_UNKNOWN },
            tau_ms: tau(q, f0),
            ring_ms: tau(if tuned { 0.8 * q } else { RING_Q }, f0),
            cap,
            brake: BRAKE,
            push: PUSH,
        }
    }

    fn at(self, mix: &Mix) -> Plan {
        let harder = if mix.mode == Mode::Vocals { 0.0 } else { above(mix.beats) };
        Plan { push: PUSH + PUSH_HARDER * harder, ..self }
    }

    fn push_for(&self, want: f32, motion: f32) -> f32 {
        let keep = (-1.0 / self.tau_ms).exp();
        ((want - motion * keep) / (1.0 - keep)).clamp(-self.brake, self.push)
    }

    fn tap_level(&self, intensity: f32, reach: f32) -> f32 {
        let curve = ((reach / self.weak).ln() / (1.0 / WEAK_INTENSITY).ln()).clamp(0.5, CURVE);
        reach * intensity.powf(curve)
    }
}

fn steady_level(gain: f32, intensity: f32) -> f32 {
    (gain * intensity.powf(CURVE)).min(SCALE)
}

struct Tap {
    from: usize,
    attack: f32,
    peak: f32,
    fall: f32,
    decay: f32,
    level: f32,
    usual: f32,
    gap: f32,
    duck: f32,
}

fn knee(level: f32, cap: f32, slope: f32) -> f32 {
    level / (1.0 + (level / cap).powi(4)).powf((1.0 - slope) / 4.0)
}

fn risen(k: f32, attack: f32) -> f32 {
    if k < attack { 0.5 - 0.5 * (PI * (k + 1.0) / (attack + 1.0)).cos() } else { 1.0 }
}

fn tap(e: &Event, plan: &Plan, mix: &Mix) -> Tap {
    let s = e.sharpness.clamp(0.0, 1.0);
    let i = e.strength.clamp(0.0, 1.0);
    let (decay, edge, gap, duck) = match e.kind {
        Kind::Kick => (55.0, EDGE_ROUND_MS, 0.0, 0.5),
        Kind::Snare => (35.0, EDGE_ROUND_MS, 0.0, 0.5),
        Kind::Hat => (11.0, EDGE_ROUND_MS, 1.0, 1.0),
        Kind::Other => (60.0, EDGE_ROUND_MS, 0.0, 0.5),
        Kind::Bass => (90.0, EDGE_SOFT_MS, 0.5, 0.7),
        Kind::Instrument | Kind::Vocal | Kind::VocalOnly => (60.0, EDGE_SOFT_MS, 0.5, 0.7),
    };
    let attack = edge * (1.0 - s);
    let more = above(mix.beats).powf(1.5);
    let quiet = beats_gain(mix);
    let reach = 1.0 - (-(ROUND_RISE_MS + (CRISP_RISE_MS - ROUND_RISE_MS) * s) / plan.tau_ms).exp();
    let floor = TAP_FLOOR.min(i) * (mix.strength / LIGHT).min(1.0);
    let push = |i: f32| {
        let push = SCALE * plan.tap_level(i, reach);
        if gap == 0.0 { push * (push / plan.cap).powf(TILT) } else { push }
    };
    let usual = push((i * mix.strength).max(floor));
    let full = usual * (push(1.0) / usual).powf(0.8 * more);
    let level = quiet * 10f32.powf(above(mix.beats) * BEATS_UP_DB / 20.0) * knee(full, plan.cap, TAP_SLOPE);
    let loud = ((quiet * full / plan.cap - BODY_FROM) / BODY_OVER).clamp(0.0, 1.0).powf(1.3);
    let decay = if e.decay_ms > 0.0 { e.decay_ms } else { decay } * (1.0 + 0.4 * more);
    let body = (HOLD_MS + loud * (BODY_CRISP_MS + BODY_ROUND_MS * (1.0 - s).powi(3))) * (1.0 + 1.6 * more) + 40.0 * more;
    let body = body.min(LONGEST_MS + 70.0 * more - 0.45 * decay).max(HOLD_MS);
    let (mut motion, mut half, mut peak) = (0f32, 0f32, 0f32);
    while motion < 0.97 * level && peak < 90.0 {
        motion += (plan.push_for(level * risen(peak, attack), motion) - motion) * (1.0 - (-1.0 / plan.tau_ms).exp());
        peak += 1.0;
        if motion < 0.5 * level {
            half = peak;
        }
    }
    Tap {
        from: (e.t_ms as usize).saturating_sub((half + 1.0 + EARLY_MS).round() as usize),
        attack,
        peak,
        fall: peak + body,
        decay,
        level,
        usual: knee(usual, plan.cap, TAP_SLOPE),
        gap,
        duck: f32::powf(duck, CURVE),
    }
}

fn smooth(v: &[f32], width: usize) -> Vec<f32> {
    let window: Vec<f32> = (1..=width).map(|k| (1.0 - (2.0 * PI * k as f32 / (width + 1) as f32).cos()) / (width + 1) as f32).collect();
    (0..v.len()).map(|i| window.iter().enumerate().map(|(k, w)| w * v.get((i + k).wrapping_sub(width / 2)).unwrap_or(&0.0)).sum()).collect()
}

fn add_line(t: &Timeline, layer: u8, line: &mut [(f32, f32)]) {
    for w in t.textures.iter().filter(|x| x.layer == layer).flat_map(|x| x.points.windows(2)) {
        let (a, b) = (w[0], w[1]);
        let from = a.0 as usize;
        for ms in from..(b.0 as usize).min(line.len()) {
            let f = (ms - from) as f32 / (b.0 - a.0) as f32;
            let v = (a.1 + (b.1 - a.1) * f).clamp(0.0, 1.0);
            if v > line[ms].0 {
                line[ms] = (v, (a.2 + (b.2 - a.2) * f).clamp(0.0, 1.0));
            }
        }
    }
}

fn hum(t: &Timeline, mix: &Mix, plan: &Plan, n: usize) -> Vec<f32> {
    let vocals_only = mix.mode == Mode::Vocals;
    let strength = mix.strength;
    let clean = vocals_only && t.textures.iter().any(|x| x.layer == LAYER_VOICE);
    let mut line = vec![(0f32, 0f32); n];
    add_line(t, if clean { LAYER_VOICE } else { LAYER_VOCAL }, &mut line);
    let mut hum: Vec<f32> = line.iter().map(|v| steady_level(plan.hum, v.0 * strength)).collect();
    for e in &t.events {
        if !(e.kind == Kind::Vocal || vocals_only && e.kind == Kind::VocalOnly) || e.t_ms as usize >= n {
            continue;
        }
        let level = steady_level(plan.hum, e.strength.clamp(0.0, 1.0) * strength);
        let fall = SWELL_FALL * if e.decay_ms > 0.0 { e.decay_ms } else { 40.0 };
        let from = (e.t_ms as usize).saturating_sub(EARLY_MS as usize);
        for (k, h) in hum[from..].iter_mut().take(2 * fall as usize).enumerate() {
            *h = h.max(level * 10f32.powf(-(k as f32) / fall));
        }
    }
    smooth(&hum, HUM_EDGE_MS)
}

fn wanted_motion(t: &Timeline, mix: &Mix, plan: &Plan, n: usize) -> Vec<f32> {
    let mut hum = if mix.mode == Mode::Beats { vec![0f32; n] } else { hum(t, mix, plan, n) };
    let sung = vocals_gain(mix);
    let firm = 1.0 - 0.7 * above(mix.vocals);
    if mix.mode == Mode::Vocals {
        return hum.iter().map(|h| knee(sung * h, SUNG_PEAK * plan.cap, SUNG_SLOPE * firm)).collect();
    }
    let (mut bass, mut melody) = (vec![(0f32, 0f32); n], vec![(0f32, 0f32); n]);
    add_line(t, LAYER_BASS, &mut bass);
    add_line(t, LAYER_MELODY, &mut melody);
    let bed_gain = if mix.mode == Mode::Beats { 0.0 } else { SCALE * plan.makeup * plan.quieter * beats_gain(mix) };
    let strength = mix.strength;
    let mut grain = 0f32;
    let bed: Vec<f32> = bass
        .iter()
        .zip(&melody)
        .map(|(b, m)| {
            grain = (grain + (GRAIN_LOW_HZ + (GRAIN_HIGH_HZ - GRAIN_LOW_HZ) * b.1) / 1000.0).fract();
            let depth = GRAIN_DEPTH * (1.0 - b.1);
            (steady_level(bed_gain, b.0 * strength) * (1.0 + depth * (2.0 * PI * grain).cos())).max(steady_level(bed_gain, m.0 * strength))
        })
        .collect();

    let mut taps: Vec<Tap> = t
        .events
        .iter()
        .filter(|e| !matches!(e.kind, Kind::Vocal | Kind::VocalOnly) && (e.t_ms as usize) < n && e.strength > 0.0)
        .map(|e| tap(e, plan, mix))
        .collect();
    taps.sort_by_key(|x| x.from);
    let mut beside = vec![1f32; n];
    for x in taps.iter().filter(|x| x.gap == 0.0) {
        beside[x.from.saturating_sub(BEAT_REACH_MS)..(x.from + BEAT_REACH_MS).min(n)].fill(plan.hum_in_mix);
    }
    hum.iter_mut().zip(smooth(&beside, BEAT_STEP_MS)).for_each(|(h, b)| *h *= b);
    let mut hits = vec![0f32; n];
    let mut duck = vec![1f32; n];
    let mut calm = vec![1f32; n];
    let mut busy = 0usize;
    for (at, x) in taps.iter().enumerate() {
        let gap = x.from.saturating_sub(GAP_MS).max(busy).min(x.from);
        let around = bed[gap];
        let level = x.level.max((STAND_OUT * around).min(plan.cap));
        let under = x.duck.min(UNDER_TAP * level / around.max(1e-6));
        for ms in gap..x.from {
            hits[ms] = hits[ms].min(x.gap * UNDER_TAP * level);
            duck[ms] = duck[ms].min(x.gap.min(under));
        }
        for k in 1..=LEAD_MS.min(x.from) {
            let near = 1.0 - k as f32 / (LEAD_MS + 1) as f32;
            hits[x.from - k] = hits[x.from - k].max(LEAD_LEVEL * level * near * near);
        }
        let next = taps.get(at + 1);
        for (k, h) in hits[x.from..].iter_mut().take((x.fall + 2.0 * x.decay) as usize).enumerate() {
            let k = k as f32;
            let shape = 10f32.powf(-(k - x.fall).max(0.0) / x.decay - BODY_SAG * (k.min(x.fall) - x.peak).max(0.0) / x.decay.max(55.0));
            let room = match next {
                Some(y) if k > x.peak => DIP * y.level * (((y.from - x.from) as f32 - k) / plan.ring_ms).exp(),
                _ => 1.0,
            };
            *h = h.max((level * risen(k, x.attack) * shape).min(room));
        }
        let held = x.fall + x.decay;
        for (k, d) in duck[x.from..].iter_mut().take((held + RELEASE_MS) as usize).enumerate() {
            let f = ((k as f32 - held) / RELEASE_MS).clamp(0.0, 1.0);
            *d = d.min(under + (1.0 - under) * f * f * (3.0 - 2.0 * f));
        }
        if x.gap == 0.0 {
            let near = x.from.saturating_sub(HUM_REACH_MS)..(x.from + HUM_REACH_MS).min(n);
            let loudest = hum[near.clone()].iter().cloned().fold(1e-6, f32::max);
            for c in &mut calm[near] {
                *c = c.min(HUM_UNDER_TAP * x.usual / (plan.makeup * loudest));
            }
        }
        busy = x.from + x.peak as usize;
    }
    hum.iter_mut().zip(smooth(&calm, HUM_STEP_MS)).for_each(|(h, c)| *h *= c);
    (0..n).map(|ms| hits[ms].max(knee((bed[ms] * duck[ms]).max(sung * hum[ms]), UNDER_PEAK * plan.cap, UNDER_SLOPE * firm))).collect()
}

fn drive(t: &Timeline, mix: &Mix, plan: &Plan, n: usize) -> Vec<f32> {
    let keep = (-1.0 / plan.tau_ms).exp();
    let mut motion = 0f32;
    let push: Vec<f32> = wanted_motion(t, mix, plan, n)
        .iter()
        .map(|want| {
            let push = plan.push_for(*want, motion);
            motion = motion * keep + push * (1.0 - keep);
            push
        })
        .collect();
    smooth(&push, DRIVE_EDGE_MS)
}

pub fn pulses(t: &Timeline, mix: &Mix, motor: &Motor, step_ms: usize) -> Vec<u8> {
    let n = t.duration_ms as usize + TAIL_MS;
    let step_ms = step_ms.max(1);
    let mix = &mix.clamped();
    if !(mix.strength > 0.0) {
        return vec![0; n.div_ceil(step_ms)];
    }
    let plan = Plan::new(motor).at(mix);
    let plan = Plan { makeup: 1.0, hum: HUM_KNOWN, weak: WEAK_LEVEL, ring_ms: 1.25 * plan.ring_ms, brake: 0.0, ..plan };
    drive(t, mix, &plan, n).chunks(step_ms).map(|c| (c.iter().sum::<f32>() / c.len() as f32 * 255.0).round() as u8).collect()
}

pub fn render(t: &Timeline, mix: &Mix, motor: &Motor, rate: u32) -> Vec<f32> {
    let n = t.duration_ms as usize + TAIL_MS;
    let mut out = vec![0f32; (n as u64 * rate as u64 / 1000) as usize];
    let mix = &mix.clamped();
    if !(mix.strength > 0.0) {
        return out;
    }
    let plan = Plan::new(motor).at(mix);
    let step = TAU * plan.f0 as f64 / rate as f64;
    let (ds, dc) = (step.sin() as f32, step.cos() as f32);
    let (mut gain, mut from) = (0f32, 0usize);
    for (ms, &next) in drive(t, mix, &plan, n).iter().enumerate() {
        let to = ((ms as u64 + 1) * rate as u64 / 1000) as usize;
        if next != 0.0 || gain != 0.0 {
            let slope = (next - gain) / (to - from).max(1) as f32;
            let phase = (step * (from + 1) as f64) % TAU;
            let (mut s, mut c) = (phase.sin() as f32, phase.cos() as f32);
            for v in &mut out[from..to] {
                gain += slope;
                *v = gain * s;
                (s, c) = (s * dc + c * ds, c * dc - s * ds);
            }
        }
        gain = next;
        from = to;
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    const RATE: u32 = 16000;
    const UNKNOWN: Motor = Motor { f0: 0.0, q: 0.0 };
    const REAL: [Motor; 5] = [
        Motor { f0: 145.0, q: 6.0 },
        Motor { f0: 160.0, q: 16.0 },
        Motor { f0: 170.0, q: 10.0 },
        Motor { f0: 190.0, q: 6.0 },
        Motor { f0: 190.0, q: 16.0 },
    ];

    fn motion(drive: &[f32], m: &Motor, rate: u32) -> Vec<f32> {
        let w = TAU * m.f0 as f64;
        let k = w / (w / (2.0 * rate as f64)).tan();
        let (d, s, q) = (k * k, w * k / m.q as f64, w * w);
        let (b, a0) = (d / m.q as f64, d + s + q);
        let (a1, a2) = (2.0 * (q - d) / a0, (d - s + q) / a0);
        let (mut x1, mut x2, mut y1, mut y2) = (0f64, 0f64, 0f64, 0f64);
        let raw: Vec<f64> = drive
            .iter()
            .map(|&x| {
                let x = x as f64;
                let y = b / a0 * (x - 2.0 * x1 + x2) - a1 * y1 - a2 * y2;
                (x2, x1, y2, y1) = (x1, x, y1, y);
                y
            })
            .collect();
        let quarter = (rate as f32 / m.f0 / 4.0).round() as usize;
        let cycle = quarter * 2;
        let power: Vec<f64> = (0..raw.len()).map(|i| raw[i] * raw[i] + if i >= quarter { raw[i - quarter] * raw[i - quarter] } else { 0.0 }).collect();
        let per_ms = rate as usize / 1000;
        (0..raw.len() / per_ms)
            .map(|ms| {
                let at = ms * per_ms;
                let span = &power[at.saturating_sub(cycle / 2)..(at + cycle / 2).min(power.len())];
                (span.iter().sum::<f64>() / span.len() as f64).sqrt() as f32
            })
            .collect()
    }

    fn hit(t_ms: u32, kind: Kind, strength: f32, sharpness: f32, decay_ms: f32) -> Event {
        Event { t_ms, kind, strength, sharpness, decay_ms }
    }

    fn score(events: Vec<Event>, lines: Vec<(u8, Vec<(u32, f32, f32)>)>) -> Timeline {
        let textures = lines.into_iter().map(|(layer, points)| crate::transient::Texture { layer, points }).collect();
        Timeline { duration_ms: 3000, source: 0, events, textures }
    }

    fn line(layer: u8, from: u32, to: u32, level: f32, sharp: f32) -> (u8, Vec<(u32, f32, f32)>) {
        (layer, (from..=to).step_by(20).map(|t| (t, level, sharp)).collect())
    }

    fn top(e: &[f32]) -> f32 {
        e.iter().cloned().fold(0.0, f32::max)
    }

    fn stop_ms(e: &[f32], share: f32) -> usize {
        e.iter().rposition(|&v| v > share * top(e)).unwrap() - 500
    }

    fn each_motor(mut check: impl FnMut(&Motor, &Motor)) {
        for real in &REAL {
            check(real, real);
            check(&UNKNOWN, real);
        }
    }

    fn shaking(e: &[f32]) -> f32 {
        let e = &smooth(e, 12);
        let slow = smooth(e, 125);
        let mid = 200..e.len() - 200;
        (mid.clone().map(|i| (e[i] - slow[i]).powi(2)).sum::<f32>() / mid.map(|i| e[i] * e[i]).sum::<f32>()).sqrt()
    }

    fn mix(mode: Mode, strength: f32) -> Mix {
        Mix { mode, strength, beats: 0.5, vocals: 0.5 }
    }

    fn feel(s: &Timeline, mode: Mode, guess: &Motor, real: &Motor) -> Vec<f32> {
        motion(&render(s, &mix(mode, 1.0), guess, RATE), real, RATE)
    }

    #[test]
    fn nothing_in_nothing_out() {
        let y = render(&score(vec![], vec![]), &mix(Mode::Full, 1.0), &UNKNOWN, RATE);
        assert!(y.len() >= 3 * RATE as usize && y.iter().all(|&v| v == 0.0));
        let busy = score(vec![hit(500, Kind::Kick, 1.0, 0.2, 0.0)], vec![line(LAYER_BASS, 0, 2900, 0.5, 0.1)]);
        assert!(render(&busy, &mix(Mode::Full, 0.0), &UNKNOWN, RATE).iter().all(|&v| v == 0.0));
    }

    #[test]
    fn hidden_syllables_are_felt_only_in_vocals_only() {
        let kick = hit(500, Kind::Kick, 1.0, 0.2, 60.0);
        let full = score(vec![kick.clone()], vec![]);
        let hidden = score(vec![kick, hit(1500, Kind::VocalOnly, 0.6, 0.5, 40.0)], vec![]);
        let plain = score(vec![hit(1500, Kind::Vocal, 0.6, 0.5, 40.0)], vec![]);
        assert_eq!(render(&hidden, &mix(Mode::Full, 1.0), &UNKNOWN, RATE), render(&full, &mix(Mode::Full, 1.0), &UNKNOWN, RATE));
        assert_eq!(render(&hidden, &mix(Mode::Vocals, 1.0), &UNKNOWN, RATE), render(&plain, &mix(Mode::Vocals, 1.0), &UNKNOWN, RATE));
    }

    #[test]
    fn silence_between_events_is_silent() {
        let s = score(vec![hit(500, Kind::Kick, 1.0, 0.2, 60.0)], vec![line(LAYER_BASS, 1500, 2000, 0.4, 0.1)]);
        each_motor(|guess, real| {
            let y = render(&s, &mix(Mode::Full, 1.0), guess, RATE);
            let at = |ms: usize| ms * RATE as usize / 1000;
            for (a, b) in [(0, 430), (700, 1490), (2060, 5000)] {
                assert!(y[at(a)..at(b)].iter().all(|v| v.abs() < 1e-3), "{real:?} {a}");
            }
        });
    }

    #[test]
    fn stronger_hits_move_the_motor_more() {
        each_motor(|guess, real| {
            for (kind, sharp) in [(Kind::Kick, 0.2), (Kind::Snare, 0.6), (Kind::Hat, 0.9), (Kind::Bass, 0.1)] {
                let peaks: Vec<f32> = [0.3, 0.45, 0.65, 0.95]
                    .iter()
                    .map(|&i| top(&motion(&render(&score(vec![hit(500, kind, i, sharp, 0.0)], vec![]), &mix(Mode::Full, 1.0), guess, RATE), real, RATE)))
                    .collect();
                assert!(peaks[0] > 0.03, "{kind:?} {real:?} {peaks:?}");
                assert!(peaks.windows(2).all(|w| w[1] > 1.1 * w[0]), "{kind:?} {real:?} {peaks:?}");
            }
        });
    }

    #[test]
    fn sharp_taps_are_shorter_than_round_ones() {
        let felt = |e: Event, guess: &Motor, real: &Motor| {
            let e = motion(&render(&score(vec![e], vec![]), &mix(Mode::Full, 1.0), guess, RATE), real, RATE);
            (e.iter().filter(|&&v| v > 0.3 * top(&e)).count(), stop_ms(&e, 0.3))
        };
        let round = |guess: &Motor, real: &Motor| felt(hit(500, Kind::Kick, 0.8, 0.1, 0.0), guess, real);
        let crisp = |guess: &Motor, real: &Motor| felt(hit(500, Kind::Hat, 0.8, 1.0, 0.0), guess, real);
        for real in &REAL {
            let (r, c) = (round(real, real), crisp(real, real));
            assert!(1.8 * c.0 as f32 <= r.0 as f32 && c.1 < r.1, "{real:?} {c:?} {r:?}");
        }
        let blind = |f: &dyn Fn(&Motor, &Motor) -> (usize, usize)| REAL.iter().map(|real| f(&UNKNOWN, real).0).sum::<usize>() as f32;
        assert!(1.2 * blind(&crisp) < blind(&round), "{} {}", blind(&crisp), blind(&round));
    }

    #[test]
    fn a_known_motor_is_braked() {
        let real = Motor { f0: 160.0, q: 16.0 };
        let ring = 2.3 * 1000.0 * real.q / (PI * real.f0);
        let e = motion(&render(&score(vec![hit(500, Kind::Hat, 0.6, 1.0, 12.0)], vec![]), &mix(Mode::Full, 1.0), &real, RATE), &real, RATE);
        assert!((stop_ms(&e, 0.1) as f32) < 0.5 * ring);
    }

    #[test]
    fn taps_are_half_risen_just_before_the_sound() {
        for real in &REAL {
            for (kind, i, s) in [(Kind::Kick, 1.0, 0.2), (Kind::Kick, 0.5, 0.2), (Kind::Snare, 0.8, 0.6), (Kind::Hat, 0.35, 0.95), (Kind::Instrument, 0.4, 0.45)] {
                let e = motion(&render(&score(vec![hit(500, kind, i, s, 0.0)], vec![]), &mix(Mode::Full, 1.0), real, RATE), real, RATE);
                let half = e.iter().position(|&v| v > 0.5 * top(&e)).unwrap();
                let peak = e.iter().position(|&v| v > 0.95 * top(&e)).unwrap();
                assert!((486..=498).contains(&half), "{kind:?} {i} {real:?} {half}");
                assert!((488..=515).contains(&peak), "{kind:?} {i} {real:?} {peak}");
            }
        }
    }

    #[test]
    fn texture_carries_on_between_taps_and_taps_stand_out() {
        let taps: Vec<Event> = (0..8).map(|k| hit(400 + 300 * k, if k % 2 == 0 { Kind::Kick } else { Kind::Hat }, if k % 2 == 0 { 0.8 } else { 0.35 }, 0.3, 0.0)).collect();
        let s = score(taps.clone(), vec![line(LAYER_BASS, 0, 3000, 0.35, 0.1)]);
        each_motor(|guess, real| {
            let e = motion(&render(&s, &mix(Mode::Full, 1.0), guess, RATE), real, RATE);
            for from in (100..2800).step_by(20) {
                assert!(top(&e[from..from + 160]) > 0.03, "{guess:?} {real:?} {from}");
            }
            for t in taps.iter().filter(|t| t.kind == Kind::Kick) {
                let at = t.t_ms as usize;
                let around = e[at - 80..at - 45].iter().sum::<f32>() / 35.0;
                assert!(top(&e[at - 20..at + 25]) > 1.6 * around, "{guess:?} {real:?} {at}");
            }
        });
    }

    #[test]
    fn output_is_bounded_and_the_same_at_every_rate() {
        let taps: Vec<Event> = (0..55).map(|k| hit(50 * k, [Kind::Kick, Kind::Snare, Kind::Hat, Kind::Bass][k as usize % 4], 1.0, (k % 5) as f32 / 4.0, 200.0)).collect();
        let wild = score(taps, vec![line(LAYER_BASS, 0, 3000, 1.0, 0.0), line(LAYER_MELODY, 0, 3000, 1.0, 1.0)]);
        let calm = score(vec![hit(500, Kind::Kick, 0.8, 0.2, 60.0)], vec![line(LAYER_MELODY, 900, 2000, 0.4, 0.5)]);
        each_motor(|guess, real| {
            let base = motion(&render(&calm, &mix(Mode::Full, 1.0), guess, RATE), real, RATE);
            for rate in [8000, 44100, 48000] {
                let y = render(&wild, &mix(Mode::Full, 1.0), guess, rate);
                assert_eq!(y.len(), 5 * rate as usize);
                assert!(y.iter().all(|v| v.abs() <= 1.0));
                let e = motion(&render(&calm, &mix(Mode::Full, 1.0), guess, rate), real, rate);
                assert!((top(&e) / top(&base) - 1.0).abs() < 0.1, "{rate} {real:?} {} {}", top(&e), top(&base));
            }
        });
    }

    #[test]
    fn strength_scales_the_motion() {
        let s = score(vec![hit(500, Kind::Kick, 0.8, 0.2, 0.0)], vec![line(LAYER_BASS, 1000, 2900, 0.4, 0.1)]);
        each_motor(|guess, real| {
            let peaks = |v: f32| {
                let e = motion(&render(&s, &mix(Mode::Full, v), guess, RATE), real, RATE);
                (top(&e[400..900]), top(&e[1100..2800]))
            };
            let (light, medium, strong) = (peaks(0.3), peaks(0.6), peaks(1.0));
            assert!(light.0 > 0.0 && light.0 < medium.0 && medium.0 < strong.0, "{guess:?} {real:?}");
            assert!(light.1 > 0.0 && light.1 < medium.1 && medium.1 < strong.1, "{guess:?} {real:?}");
        });
    }

    #[test]
    fn push_rise_and_brake_are_limited() {
        let taps = (0..30).map(|k| hit(95 * k, [Kind::Kick, Kind::Snare, Kind::Hat, Kind::Bass, Kind::Other][k as usize % 5], 1.0, (k % 5) as f32 / 4.0, 30.0)).collect();
        let s = score(taps, vec![line(LAYER_BASS, 0, 3000, 1.0, 0.0), line(LAYER_VOCAL, 500, 2000, 1.0, 0.5)]);
        for m in REAL.iter().chain([&UNKNOWN]) {
            let d = drive(&s, &mix(Mode::Full, 1.0), &Plan::new(m), 5000);
            assert!(d.iter().all(|v| (-BRAKE - 1e-4..=PUSH + 1e-4).contains(v)), "{m:?}");
            assert!(d.windows(2).all(|w| (w[1] - w[0]).abs() < 0.32), "{m:?}");
            for rate in [8000, 48000] {
                assert!(top(&render(&s, &mix(Mode::Full, 1.0), m, rate)) < 0.9, "{m:?}");
            }
        }
    }

    #[test]
    fn voice_and_melody_do_not_shake() {
        for layer in [LAYER_VOCAL, LAYER_MELODY, LAYER_VOICE] {
            each_motor(|guess, real| {
                let e = feel(&score(vec![], vec![line(layer, 0, 3000, 0.5, 0.2)]), if layer == LAYER_VOICE { Mode::Vocals } else { Mode::Full }, guess, real);
                assert!(top(&e) > 0.05 && shaking(&e[..3000]) < 0.03, "{layer} {guess:?} {real:?} {} {}", top(&e), shaking(&e[..3000]));
            });
        }
        let rough = (0..300).map(|k| (k * 10, if k / 2 % 2 == 0 { 0.5 } else { 0.4 }, 0.5)).collect();
        let e = feel(&score(vec![], vec![(LAYER_VOCAL, rough)]), Mode::Full, &REAL[3], &REAL[3]);
        assert!(shaking(&e[..2900]) < 0.03, "{}", shaking(&e[..2900]));
        let bed = feel(&score(vec![], vec![line(LAYER_BASS, 0, 3000, 0.5, 0.0)]), Mode::Full, &REAL[3], &REAL[3]);
        assert!((0.03..0.12).contains(&shaking(&bed[..3000])), "{}", shaking(&bed[..3000]));
    }

    #[test]
    fn a_reported_frequency_helps_even_when_it_is_a_little_off() {
        let s = score(
            vec![hit(500, Kind::Kick, 0.8, 0.2, 0.0), hit(1000, Kind::Hat, 0.4, 0.9, 0.0)],
            vec![line(LAYER_VOCAL, 1500, 2900, 0.32, 0.5)],
        );
        let weakest = |guess: &dyn Fn(f32) -> Motor| {
            let mut low = [1f32; 3];
            for f0 in [145.0, 160.0, 190.0, 205.0] {
                for q in [6.0, 16.0] {
                    let e = feel(&s, Mode::Full, &guess(f0), &Motor { f0, q });
                    assert!(top(&e[750..900]) < 0.1 * top(&e[450..600]), "{f0} {q}");
                    for (l, v) in low.iter_mut().zip([top(&e[450..600]), top(&e[950..1100]), e[2200]]) {
                        *l = l.min(v);
                    }
                }
            }
            low
        };
        let blind = weakest(&|_| UNKNOWN);
        for off in [-12.0, -5.0, 0.0, 5.0, 12.0] {
            let told = weakest(&|f0| Motor { f0: f0 + off, q: 0.0 });
            assert!(told.iter().zip(&blind).all(|(t, b)| *t > 0.95 * b), "{off} {told:?} {blind:?}");
        }
    }

    #[test]
    fn kicks_and_snares_stand_three_times_over_the_hum() {
        for i in [0.5, 0.7, 1.0] {
            let taps: Vec<Event> = (0..5).map(|k| hit(400 + 500 * k, if k % 2 == 0 { Kind::Kick } else { Kind::Snare }, i, if k % 2 == 0 { 0.2 } else { 0.6 }, 0.0)).collect();
            let s = score(taps.clone(), vec![line(LAYER_VOCAL, 0, 3000, 0.6, 0.5)]);
            each_motor(|guess, real| {
                let e = feel(&s, Mode::Full, guess, real);
                for t in &taps {
                    let at = t.t_ms as usize;
                    let around = top(&e[at - 150..at - 40]);
                    assert!(around > 0.005 && top(&e[at - 20..at + 40]) > 3.0 * around, "{i} {guess:?} {real:?} {at} {} {around}", top(&e[at - 20..at + 40]));
                }
            });
        }
    }

    #[test]
    fn vocals_only_plays_nothing_but_the_voice() {
        let voice = vec![line(LAYER_VOICE, 1400, 2400, 0.5, 0.5)];
        let sung = vec![hit(1500, Kind::Vocal, 0.7, 0.5, 40.0), hit(1900, Kind::VocalOnly, 0.7, 0.5, 40.0)];
        let mut all = score(sung.clone(), voice.clone());
        all.textures.extend(score(vec![], vec![line(LAYER_BASS, 0, 3000, 0.5, 0.1), line(LAYER_MELODY, 0, 3000, 0.5, 0.5), line(LAYER_VOCAL, 0, 3000, 0.5, 0.5)]).textures);
        for (k, kind) in [Kind::Kick, Kind::Snare, Kind::Hat, Kind::Other, Kind::Bass, Kind::Instrument].into_iter().enumerate() {
            all.events.push(hit(300 + 400 * k as u32, kind, 1.0, 0.3, 0.0));
        }
        let y = render(&all, &mix(Mode::Vocals, 1.0), &UNKNOWN, RATE);
        assert_eq!(y, render(&score(sung, voice), &mix(Mode::Vocals, 1.0), &UNKNOWN, RATE));
        let at = |ms: usize| ms * RATE as usize / 1000;
        assert!(y[..at(1300)].iter().chain(&y[at(2500)..]).all(|&v| v.abs() < 1e-4));
        assert!(top(&y) > 0.1);
        assert_eq!(render(&all, &mix(Mode::Full, 1.0), &UNKNOWN, RATE), render(&Timeline { textures: all.textures[1..].to_vec(), ..all.clone() }, &mix(Mode::Full, 1.0), &UNKNOWN, RATE));
    }

    #[test]
    fn scores_without_a_clean_voice_use_the_vocal_line() {
        let of = |layer| render(&score(vec![], vec![line(layer, 500, 2000, 0.5, 0.5)]), &mix(Mode::Vocals, 1.0), &UNKNOWN, RATE);
        assert!(top(&of(LAYER_VOCAL)) > 0.1);
        assert_eq!(of(LAYER_VOCAL), of(LAYER_VOICE));
    }

    #[test]
    fn syllables_swell_softly() {
        for m in &REAL {
            let e = feel(&score(vec![hit(1000, Kind::VocalOnly, 0.7, 0.5, 40.0)], vec![line(LAYER_VOICE, 0, 3000, 0.45, 0.5)]), Mode::Vocals, m, m);
            let (low, high) = (e[800], top(&e[900..1200]));
            let past = |share: f32| 900 + e[900..].iter().position(|&v| v > low + share * (high - low)).unwrap();
            assert!(high > 1.25 * low, "{m:?} {low} {high}");
            assert!((25..=65).contains(&(past(0.9) - past(0.1))), "{m:?} {}", past(0.9) - past(0.1));
            assert!((980..=1005).contains(&past(0.5)), "{m:?} {}", past(0.5));
        }
    }

    #[test]
    fn pulses_follow_the_same_motion_as_the_waveform() {
        let mut t = score(
            (0..6).map(|k| hit(300 + 500 * k, if k % 2 == 0 { Kind::Kick } else { Kind::Snare }, 1.0 - 0.1 * k as f32, 0.4, 0.0)).collect(),
            vec![(LAYER_BASS, vec![(0, 0.0, 0.3), (2000, 0.6, 0.3), (3900, 0.0, 0.3)])],
        );
        t.duration_ms = 4000;
        let m = Motor { f0: 160.0, q: 8.0 };
        let level = pulses(&t, &mix(Mode::Full, 0.6), &m, 5);
        assert_eq!(level.len(), 1200);
        let plan = Plan::new(&m);
        let want = wanted_motion(&t, &mix(Mode::Full, 0.6), &plan, 6000);
        let keep = (-1.0 / plan.tau_ms).exp();
        let mut motion = 0f32;
        let (mut xy, mut xx, mut yy) = (0f32, 0f32, 0f32);
        for ms in 0..4000 {
            motion = motion * keep + level[ms / 5] as f32 / 255.0 * (1.0 - keep);
            xy += motion * want[ms];
            xx += motion * motion;
            yy += want[ms] * want[ms];
        }
        let same = xy / (xx * yy).sqrt();
        assert!(same > 0.95, "{same}");
        assert!(level[..].iter().skip(820).all(|v| *v == 0));
        assert!(pulses(&t, &mix(Mode::Full, 0.0), &m, 5).iter().all(|v| *v == 0));
    }

    #[test]
    fn pulses_of_the_hum_are_smooth() {
        let s = score(vec![hit(1500, Kind::VocalOnly, 0.7, 0.5, 40.0)], vec![(LAYER_VOICE, vec![(200, 0.0, 0.5), (300, 0.5, 0.5), (2600, 0.5, 0.5), (2750, 0.0, 0.5)])]);
        let level = pulses(&s, &mix(Mode::Vocals, 1.0), &UNKNOWN, 5);
        assert!(level.windows(2).all(|w| w[0].abs_diff(w[1]) <= 12));
        assert!(level[90..270].iter().all(|v| v.abs_diff(level[90]) <= 1) && level[90] > 60);
    }

    fn slid(mode: Mode, beats: f32, vocals: f32) -> Mix {
        Mix { mode, strength: 1.0, beats, vocals }
    }

    fn felt(e: &[f32]) -> f32 {
        10.0 * e.iter().map(|v| v * v).sum::<f32>().log10()
    }

    fn dip_db(e: &[f32], first: usize, second: usize) -> f32 {
        let gap = second - first;
        let peak = |t: usize| (t - 15..t + gap.min(40) - 15).max_by(|&a, &b| e[a].total_cmp(&e[b])).unwrap();
        let (a, b) = (peak(first), peak(second));
        20.0 * (e[a].min(e[b]) / e[a..=b].iter().cloned().fold(9.0, f32::min).max(1e-5)).log10()
    }

    fn fast_strokes() -> Vec<(Timeline, Vec<usize>, f32)> {
        let mut all = Vec::new();
        for (gap, least) in [(60, 6.0), (90, 9.0)] {
            for kind in [Kind::Kick, Kind::Snare, Kind::Other] {
                let (sharp, decay) = if kind == Kind::Snare { (0.57, 32.0) } else { (0.2, 64.0) };
                let taps: Vec<Event> = (0..8).map(|k| hit(500 + gap * k, kind, if k % 2 == 0 { 0.9 } else { 0.55 }, sharp, decay)).collect();
                all.push((score(taps, vec![]), (0..8).map(|k| (500 + gap * k) as usize).collect(), least));
            }
            let after = vec![hit(500, Kind::Kick, 1.0, 0.1, 110.0), hit(500 + gap, Kind::Snare, 0.6, 0.57, 32.0)];
            all.push((score(after, vec![]), vec![500, 500 + gap as usize], least));
        }
        all
    }

    #[test]
    fn fast_strokes_stay_apart_even_after_a_thud() {
        for real in [Motor { f0: 160.0, q: 13.0 }, Motor { f0: 175.0, q: 8.0 }, Motor { f0: 175.0, q: 16.0 }, Motor { f0: 190.0, q: 16.0 }] {
            for guess in [UNKNOWN, Motor { q: 0.0, ..real }, real] {
                for (s, at, least) in fast_strokes() {
                    for beats in [0.5, 1.0] {
                        let e = motion(&render(&s, &slid(Mode::Full, beats, 0.5), &guess, RATE), &real, RATE);
                        for w in at.windows(2) {
                            let dip = dip_db(&e, w[0], w[1]);
                            assert!(dip >= least, "{guess:?} {real:?} {beats} {at:?} {dip}");
                        }
                    }
                }
            }
        }
    }

    #[test]
    fn pulses_keep_fast_strokes_apart() {
        for q in [8.0, 16.0] {
            let keep = (-PI * 175.0 / q / 1000.0).exp();
            for (s, at, least) in fast_strokes() {
                let mut motion = 0f32;
                let e: Vec<f32> = pulses(&s, &mix(Mode::Full, 1.0), &UNKNOWN, 5)
                    .iter()
                    .flat_map(|&v| [v as f32 / 255.0; 5])
                    .map(|v| {
                        motion = motion * keep + v * (1.0 - keep);
                        motion
                    })
                    .collect();
                for w in at.windows(2) {
                    let dip = dip_db(&e, w[0], w[1]);
                    assert!(dip >= least, "{q} {at:?} {dip}");
                }
            }
        }
    }

    #[test]
    fn a_loud_round_hit_is_a_thud_and_a_light_one_a_click() {
        each_motor(|guess, real| {
            let of = |e: Event| {
                let e = feel(&score(vec![e], vec![]), Mode::Beats, guess, real);
                (e.iter().filter(|&&v| v > 0.35 * top(&e)).count() as f32, felt(&e))
            };
            let (thud, light, tek) = (of(hit(500, Kind::Kick, 1.0, 0.12, 90.0)), of(hit(500, Kind::Kick, 0.35, 0.4, 16.0)), of(hit(500, Kind::Snare, 0.7, 0.9, 12.0)));
            assert!(thud.1 - light.1 >= 12.0, "{guess:?} {real:?} {thud:?} {light:?}");
            if guess.q > 0.0 {
                assert!((60.0..=120.0).contains(&thud.0) && light.0 <= 30.0 && tek.0 <= 32.0, "{guess:?} {real:?} {thud:?} {light:?} {tek:?}");
                assert!(thud.0 >= 2.0 * light.0);
            }
        });
    }

    #[test]
    fn no_slider_and_no_score_passes_the_peak_limit() {
        let kinds = [Kind::Kick, Kind::Snare, Kind::Other, Kind::Hat, Kind::Bass, Kind::Instrument];
        let taps: Vec<Event> = (0..24).map(|k| hit(200 + [400, 120, 60][k as usize % 3] * (k % 8) + 90 * k, kinds[k as usize % 6], 1.0, (k % 5) as f32 / 4.0, [20.0, 90.0, 250.0][k as usize % 3])).collect();
        let wild = score(taps, [LAYER_BASS, LAYER_MELODY, LAYER_VOCAL, LAYER_VOICE].iter().map(|&l| line(l, 0, 3000, 1.0, 0.5)).collect());
        for real in &REAL {
            for guess in [UNKNOWN, Motor { q: 0.0, ..*real }, *real] {
                for m in [slid(Mode::Full, 0.5, 1.0), slid(Mode::Full, 1.0, 1.0), slid(Mode::Beats, 1.0, 1.0), slid(Mode::Vocals, 1.0, 1.0)] {
                    let y = render(&wild, &m, &guess, RATE);
                    assert!(top(&y) <= 0.9 + 1e-4, "{guess:?} {m:?} {}", top(&y));
                    let e = motion(&y, real, RATE);
                    let most = if m.mode == Mode::Vocals { 0.68 } else if m.beats > 0.5 { 0.8 } else { 0.56 };
                    assert!(top(&e) < most, "{guess:?} {real:?} {m:?} {}", top(&e));
                }
            }
        }
    }

    #[test]
    fn a_hit_out_of_silence_starts_gently() {
        for m in REAL.iter().chain([&UNKNOWN]) {
            for (kind, sharp) in [(Kind::Kick, 0.1), (Kind::Snare, 0.6), (Kind::Other, 0.9)] {
                let d = drive(&score(vec![hit(500, kind, 1.0, sharp, 90.0)], vec![]), &slid(Mode::Beats, 1.0, 0.5), &Plan::new(m), 5000);
                let wake = d.iter().position(|v| v.abs() > 0.005).unwrap();
                assert!(top(&d[wake..wake + 10]) < 0.11, "{m:?} {kind:?} {}", top(&d[wake..wake + 10]));
            }
        }
    }

    #[test]
    fn beats_only_is_the_taps_and_silence() {
        let taps = vec![hit(500, Kind::Kick, 0.9, 0.15, 60.0), hit(1200, Kind::Hat, 0.4, 0.9, 12.0), hit(1900, Kind::Snare, 0.8, 0.6, 32.0)];
        let mut sung = taps.clone();
        sung.push(hit(1500, Kind::Vocal, 0.8, 0.5, 40.0));
        let lines: Vec<_> = [LAYER_BASS, LAYER_MELODY, LAYER_VOCAL, LAYER_VOICE].iter().map(|&l| line(l, 0, 3000, 0.5, 0.4)).collect();
        each_motor(|guess, real| {
            let y = render(&score(sung.clone(), lines.clone()), &mix(Mode::Beats, 1.0), guess, RATE);
            assert_eq!(y, render(&score(taps.clone(), vec![]), &mix(Mode::Full, 1.0), guess, RATE));
            let at = |ms: usize| ms * RATE as usize / 1000;
            for (a, b) in [(0, 440), (800, 1150), (1320, 1850), (2150, 5000)] {
                assert!(y[at(a)..at(b)].iter().all(|v| v.abs() < 1e-3), "{real:?} {a}");
            }
        });
    }

    #[test]
    fn sliders_rise_evenly_and_leave_each_other_alone() {
        let hits = score(vec![hit(500, Kind::Kick, 0.8, 0.15, 56.0), hit(1000, Kind::Snare, 0.7, 0.57, 32.0)], vec![]);
        let voice = score(vec![], vec![line(LAYER_VOCAL, 0, 3000, 0.32, 0.5)]);
        let both = Timeline { textures: voice.textures.clone(), ..hits.clone() };
        let steps = [0.0, 0.25, 0.5, 0.75, 1.0];
        each_motor(|guess, real| {
            let of = |s: &Timeline, b: f32, v: f32| felt(&motion(&render(s, &slid(Mode::Full, b, v), guess, RATE), real, RATE));
            let beats: Vec<f32> = steps.iter().map(|&b| of(&hits, b, 0.5)).collect();
            assert!(beats.windows(2).all(|w| (2.0..7.0).contains(&(w[1] - w[0]))), "{guess:?} {real:?} {beats:?}");
            assert!((8.0..20.0).contains(&(beats[2] - beats[0])), "{beats:?}");
            let vocals: Vec<f32> = steps[1..].iter().map(|&v| of(&voice, 0.5, v)).collect();
            assert!(vocals.windows(2).all(|w| (1.5..7.0).contains(&(w[1] - w[0]))), "{guess:?} {real:?} {vocals:?}");
        });
        assert!(render(&voice, &slid(Mode::Full, 0.5, 0.0), &UNKNOWN, RATE).iter().all(|v| *v == 0.0));
        assert_eq!(render(&voice, &slid(Mode::Vocals, 0.0, 0.5), &UNKNOWN, RATE), render(&voice, &slid(Mode::Vocals, 1.0, 0.5), &UNKNOWN, RATE));
        let (low, high) = (render(&both, &slid(Mode::Full, 0.0, 0.5), &UNKNOWN, RATE), render(&both, &slid(Mode::Full, 1.0, 0.5), &UNKNOWN, RATE));
        let at = |ms: usize| ms * RATE as usize / 1000;
        assert!(low[at(1400)..].iter().zip(&high[at(1400)..]).all(|(a, b)| (a - b).abs() < 0.002));
    }

    #[test]
    fn loud_and_very_loud_stay_apart() {
        each_motor(|guess, real| {
            let kick = |i: f32| top(&feel(&score(vec![hit(500, Kind::Kick, i, 0.15, 60.0)], vec![]), Mode::Full, guess, real));
            let sung = |v: f32| top(&feel(&score(vec![], vec![line(LAYER_VOCAL, 0, 3000, v, 0.5)]), Mode::Vocals, guess, real));
            assert!(kick(1.0) > 1.09 * kick(0.8), "{guess:?} {real:?} {} {}", kick(0.8), kick(1.0));
            assert!(sung(0.72) > 1.15 * sung(0.55), "{guess:?} {real:?} {} {}", sung(0.55), sung(0.72));
        });
    }

    #[test]
    fn the_hum_steps_back_only_where_beats_play() {
        let voice = || vec![line(LAYER_VOCAL, 0, 5000, 0.35, 0.5)];
        each_motor(|guess, real| {
            let alone = feel(&score(vec![], voice()), Mode::Vocals, guess, real);
            let mixed = feel(&score(vec![hit(500, Kind::Kick, 0.6, 0.2, 60.0)], voice()), Mode::Full, guess, real);
            let level = |e: &[f32], from: usize| e[from..from + 200].iter().sum::<f32>() / 200.0;
            let (near, far) = (level(&mixed, 1000) / level(&alone, 1000), level(&mixed, 3000) / level(&alone, 3000));
            assert!((0.4..0.97).contains(&near) && (0.97..1.03).contains(&far), "{guess:?} {real:?} {near} {far}");
        });
    }

    #[test]
    fn pulses_do_not_boost_the_bass_for_an_unknown_motor() {
        let bass = score(vec![], vec![line(LAYER_BASS, 0, 3000, 0.35, 1.0)]);
        let of = |m: &Motor| pulses(&bass, &mix(Mode::Full, 1.0), m, 5).into_iter().max().unwrap();
        assert_eq!(of(&UNKNOWN), of(&Motor { f0: GUESS_F0, q: GUESS_Q }));
    }
}
