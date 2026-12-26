pub const FORMAT_VERSION: u16 = 1;
pub const ALGO_VERSION: u16 = 11;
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
    Bass = 5,
    Instrument = 6,
    VocalOnly = 7,
}

impl Kind {
    fn from_u8(v: u8) -> Option<Kind> {
        [Kind::Kick, Kind::Snare, Kind::Hat, Kind::Other, Kind::Vocal, Kind::Bass, Kind::Instrument, Kind::VocalOnly].get(v as usize).copied()
    }
}

#[derive(Clone, Debug)]
pub struct Event {
    pub t_ms: u32,
    pub kind: Kind,
    pub strength: f32,
    pub sharpness: f32,
    pub decay_ms: f32,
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
pub const LAYER_VOCAL: u8 = 2;
pub const LAYER_VOICE: u8 = 3;

pub struct Sources<'a> {
    pub drums: &'a [f32],
    pub bass: &'a [f32],
    pub melody: &'a [f32],
    pub other: &'a [f32],
    pub separated: bool,
}

pub(crate) fn percentile(values: &[f32], q: f32) -> f32 {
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

fn q8(v: f32) -> u8 {
    (v.clamp(0.0, 1.0) * 255.0).round() as u8
}

impl Timeline {
    pub fn from_bytes(bytes: &[u8]) -> Option<Timeline> {
        let mut rest = bytes.strip_prefix(b"STHT")?;
        let mut take = |n: usize| {
            let (head, tail) = rest.split_at_checked(n)?;
            rest = tail;
            Some(head)
        };
        let u16_of = |b: &[u8]| u16::from_le_bytes([b[0], b[1]]);
        let u32_of = |b: &[u8]| u32::from_le_bytes([b[0], b[1], b[2], b[3]]);
        let part = |v: u8| v as f32 / 255.0;
        let head = take(16)?;
        if u16_of(head) != FORMAT_VERSION || u16_of(&head[2..]) != ALGO_VERSION {
            return None;
        }
        let (source, duration_ms) = (head[4], u32_of(&head[8..]));
        let mut events = Vec::new();
        for _ in 0..u32_of(&head[12..]) {
            let b = take(8)?;
            events.push(Event { t_ms: u32_of(b), kind: Kind::from_u8(b[4])?, strength: part(b[5]), sharpness: part(b[6]), decay_ms: b[7] as f32 * 4.0 });
        }
        let mut textures = Vec::new();
        for _ in 0..u32_of(take(4)?) {
            let b = take(8)?;
            let mut t = u32_of(&b[4..]);
            let mut points = Vec::with_capacity(u16_of(&b[2..]) as usize);
            for _ in 0..u16_of(&b[2..]) {
                let p = take(4)?;
                t = t.checked_add(u16_of(p) as u32)?;
                points.push((t, part(p[2]), part(p[3])));
            }
            textures.push(Texture { layer: b[0], points });
        }
        Some(Timeline { duration_ms, source, events, textures })
    }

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
            out.push((e.decay_ms / 4.0).round() as u8);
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

    #[test]
    fn scores_survive_a_round_trip_and_damage_is_refused() {
        let score = Timeline {
            duration_ms: 2000,
            source: SOURCE_PC,
            events: vec![
                Event { t_ms: 500, kind: Kind::Kick, strength: 1.0, sharpness: 0.2, decay_ms: 60.0 },
                Event { t_ms: 1500, kind: Kind::Instrument, strength: 0.4, sharpness: 0.6, decay_ms: 0.0 },
            ],
            textures: vec![Texture { layer: LAYER_VOCAL, points: vec![(0, 0.0, 0.5), (900, 1.0, 0.5), (1900, 0.0, 0.5)] }],
        };
        let bytes = score.to_bytes();
        let back = Timeline::from_bytes(&bytes).unwrap();
        assert_eq!((back.duration_ms, back.source, back.events.len()), (2000, SOURCE_PC, 2));
        assert_eq!((back.events[1].t_ms, back.events[1].kind, back.events[0].decay_ms), (1500, Kind::Instrument, 60.0));
        assert_eq!(back.textures[0].points.iter().map(|p| p.0).collect::<Vec<_>>(), [0, 900, 1900]);
        assert_eq!(back.to_bytes(), bytes);
        for cut in 0..bytes.len() {
            assert!(Timeline::from_bytes(&bytes[..cut]).is_none());
        }
    }
}
