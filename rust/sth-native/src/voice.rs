use crate::dsp::{bit_reverse_table, fft};
use std::f32::consts::PI;

const SIZE: usize = 2048;
const HOP: usize = 512;
const HALF: usize = SIZE / 2;
pub const BINS: usize = HALF + 1;
const QUIET: f32 = 0.001;

pub fn frames(samples: usize) -> usize {
    samples / HOP + 1
}

pub fn apart(x: &[f32], share: &[u8]) -> Option<Vec<f32>> {
    let n = x.len();
    if n <= SIZE || share.len() != frames(n) * BINS {
        return None;
    }
    let turn = |k: usize| 2.0 * PI * k as f32 / SIZE as f32;
    let window: Vec<f32> = (0..SIZE).map(|k| 0.5 - 0.5 * turn(k).cos()).collect();
    let (cos, sin): (Vec<f32>, Vec<f32>) = (0..HALF).map(|k| (turn(k).cos(), -turn(k).sin())).unzip();
    let order = bit_reverse_table(SIZE);
    let mirrored = |i: usize| if i < HALF { x[HALF - i] } else if i - HALF < n { x[i - HALF] } else { x[2 * n - 2 - (i - HALF)] };
    let (mut re, mut im) = (vec![0f32; SIZE], vec![0f32; SIZE]);
    let (mut sum, mut weight) = (vec![0f32; n + SIZE], vec![0f32; n + SIZE]);
    for (t, gains) in share.chunks_exact(BINS).enumerate() {
        let at = t * HOP;
        for k in 0..SIZE {
            re[k] = mirrored(at + k) * window[k];
        }
        im.fill(0.0);
        fft(&mut re, &mut im, false, &cos, &sin, &order);
        for k in 0..SIZE {
            let g = gains[k.min(SIZE - k)] as f32 / 255.0;
            re[k] *= g;
            im[k] *= g;
        }
        fft(&mut re, &mut im, true, &cos, &sin, &order);
        for k in 0..SIZE {
            sum[at + k] += re[k] * window[k];
            weight[at + k] += window[k] * window[k];
        }
    }
    Some((HALF..HALF + n).map(|i| sum[i] / weight[i].max(QUIET)).collect())
}

#[cfg(test)]
mod tests {
    use super::*;

    fn song(n: usize) -> Vec<f32> {
        (0..n).map(|i| 0.3 * (0.02 * i as f32).sin() + 0.2 * (0.9 * i as f32).sin()).collect()
    }

    fn rms(x: &[f32]) -> f32 {
        (x.iter().map(|v| v * v).sum::<f32>() / x.len() as f32).sqrt()
    }

    #[test]
    fn a_full_share_gives_the_song_back_and_none_gives_silence() {
        for n in [2049, 22_050, 22_100] {
            let x = song(n);
            let same = apart(&x, &vec![255; frames(n) * BINS]).unwrap();
            assert!(same.iter().zip(&x).all(|(a, b)| (a - b).abs() < 2e-3), "{n}");
            assert!(apart(&x, &vec![0; frames(n) * BINS]).unwrap().iter().all(|v| *v == 0.0));
        }
    }

    #[test]
    fn only_the_shared_part_of_the_spectrum_is_kept() {
        let x = song(44_100);
        let share: Vec<u8> = (0..frames(x.len()) * BINS).map(|i| if i % BINS > 100 { 255 } else { 0 }).collect();
        let high: Vec<f32> = (0..x.len()).map(|i| 0.2 * (0.9 * i as f32).sin()).collect();
        let left: Vec<f32> = apart(&x, &share).unwrap().iter().zip(&high).map(|(a, b)| a - b).collect();
        assert!(rms(&left[4096..40_000]) < 0.01 * rms(&x));
    }

    #[test]
    fn sizes_that_do_not_fit_are_refused() {
        assert!(apart(&song(2048), &[]).is_none());
        assert!(apart(&song(9000), &[1, 2, 3]).is_none());
    }
}
