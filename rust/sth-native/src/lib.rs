pub mod dsp;

use jni::objects::{JClass, JFloatArray, JIntArray, ReleaseMode};
use jni::sys::{jboolean, jint, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use std::panic::{catch_unwind, AssertUnwindSafe};

pub fn box_blur(pixels: &mut [i32], width: usize, height: usize, radius: usize, passes: usize) {
    if width < 2 || height < 2 || pixels.len() < width * height {
        return;
    }
    let pixels = &mut pixels[..width * height];
    let mut scratch = vec![0i32; pixels.len()];
    for _ in 0..passes {
        blur_pass(pixels, &mut scratch, width, height, radius, true);
        blur_pass(&scratch, pixels, width, height, radius, false);
    }
}

fn blur_pass(source: &[i32], target: &mut [i32], width: usize, height: usize, radius: usize, horizontal: bool) {
    let (major, minor) = if horizontal { (width, height) } else { (height, width) };
    let window = (radius * 2 + 1) as i32;
    let half = window / 2;
    let reach = radius as isize;
    let last = major as isize - 1;
    for fixed in 0..minor {
        let at = |position: isize| -> i32 {
            let p = position.clamp(0, last) as usize;
            if horizontal { source[fixed * width + p] } else { source[p * width + fixed] }
        };
        let (mut red, mut green, mut blue) = (0i32, 0i32, 0i32);
        for offset in -reach..=reach {
            let color = at(offset);
            red += (color >> 16) & 0xFF;
            green += (color >> 8) & 0xFF;
            blue += color & 0xFF;
        }
        for moving in 0..major {
            let index = if horizontal { fixed * width + moving } else { moving * width + fixed };
            target[index] = (0xFF00_0000u32 as i32)
                | (((red + half) / window) << 16)
                | (((green + half) / window) << 8)
                | ((blue + half) / window);
            let leaving = at(moving as isize - reach);
            let entering = at(moving as isize + reach + 1);
            red += ((entering >> 16) & 0xFF) - ((leaving >> 16) & 0xFF);
            green += ((entering >> 8) & 0xFF) - ((leaving >> 8) & 0xFF);
            blue += (entering & 0xFF) - (leaving & 0xFF);
        }
    }
}

fn guarded(body: impl FnOnce() -> Option<bool>) -> jboolean {
    match catch_unwind(AssertUnwindSafe(body)) {
        Ok(Some(true)) => JNI_TRUE,
        _ => JNI_FALSE,
    }
}

fn layout(n: jint, hop: jint, t: jint, f: jint) -> Option<dsp::Layout> {
    if n <= 0 || hop <= 0 || t <= 0 || f <= 0 {
        return None;
    }
    Some(dsp::Layout { n: n as usize, hop: hop as usize, t: t as usize, f: f as usize })
}

#[no_mangle]
pub extern "system" fn Java_com_sound_to_haptics_ui_bitchord_NativeImage_boxBlur(
    mut env: JNIEnv,
    _class: JClass,
    pixels: JIntArray,
    width: jint,
    height: jint,
    radius: jint,
    passes: jint,
) {
    if width < 2 || height < 2 || radius < 0 || passes <= 0 {
        return;
    }
    guarded(|| {
        let mut elements = unsafe { env.get_array_elements(&pixels, ReleaseMode::CopyBack) }.ok()?;
        box_blur(&mut elements, width as usize, height as usize, radius as usize, passes as usize);
        Some(true)
    });
}

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_sound_to_haptics_haptics_stems_NativeDsp_stft(
    mut env: JNIEnv,
    _class: JClass,
    x: JFloatArray,
    frames: jint,
    n: jint,
    hop: jint,
    t: jint,
    f: jint,
    window: JFloatArray,
    cos: JFloatArray,
    sin: JFloatArray,
    spec_re: JFloatArray,
    spec_im: JFloatArray,
    mag: JFloatArray,
) -> jboolean {
    guarded(|| {
        let layout = layout(n, hop, t, f)?;
        if frames <= 0 {
            return None;
        }
        unsafe {
            let x = env.get_array_elements(&x, ReleaseMode::NoCopyBack).ok()?;
            let window = env.get_array_elements(&window, ReleaseMode::NoCopyBack).ok()?;
            let cos = env.get_array_elements(&cos, ReleaseMode::NoCopyBack).ok()?;
            let sin = env.get_array_elements(&sin, ReleaseMode::NoCopyBack).ok()?;
            let mut spec_re = env.get_array_elements(&spec_re, ReleaseMode::CopyBack).ok()?;
            let mut spec_im = env.get_array_elements(&spec_im, ReleaseMode::CopyBack).ok()?;
            let mut mag = env.get_array_elements(&mag, ReleaseMode::CopyBack).ok()?;
            Some(dsp::stft(&layout, &x, frames as usize, &window, &cos, &sin, &mut spec_re, &mut spec_im, &mut mag))
        }
    })
}

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_sound_to_haptics_haptics_stems_NativeDsp_istft(
    mut env: JNIEnv,
    _class: JClass,
    spec_re: JFloatArray,
    spec_im: JFloatArray,
    est: JFloatArray,
    stems: jint,
    frames: jint,
    n: jint,
    hop: jint,
    t: jint,
    f: jint,
    window: JFloatArray,
    cos: JFloatArray,
    sin: JFloatArray,
    acc: JFloatArray,
) -> jboolean {
    guarded(|| {
        let layout = layout(n, hop, t, f)?;
        if frames <= 0 || stems <= 0 {
            return None;
        }
        unsafe {
            let spec_re = env.get_array_elements(&spec_re, ReleaseMode::NoCopyBack).ok()?;
            let spec_im = env.get_array_elements(&spec_im, ReleaseMode::NoCopyBack).ok()?;
            let est = env.get_array_elements(&est, ReleaseMode::NoCopyBack).ok()?;
            let window = env.get_array_elements(&window, ReleaseMode::NoCopyBack).ok()?;
            let cos = env.get_array_elements(&cos, ReleaseMode::NoCopyBack).ok()?;
            let sin = env.get_array_elements(&sin, ReleaseMode::NoCopyBack).ok()?;
            let mut acc = env.get_array_elements(&acc, ReleaseMode::CopyBack).ok()?;
            Some(dsp::istft(
                &layout,
                &spec_re,
                &spec_im,
                &est,
                stems as usize,
                frames as usize,
                &window,
                &cos,
                &sin,
                &mut acc,
            ))
        }
    })
}

#[cfg(test)]
mod tests {
    use super::box_blur;

    #[test]
    fn flat_image_stays_flat() {
        let mut pixels = vec![0xFF336699u32 as i32; 16 * 9];
        box_blur(&mut pixels, 16, 9, 2, 3);
        assert!(pixels.iter().all(|&p| p == 0xFF336699u32 as i32));
    }

    #[test]
    fn spreads_a_bright_dot_and_keeps_alpha_opaque() {
        let mut pixels = vec![0xFF000000u32 as i32; 9 * 9];
        pixels[4 * 9 + 4] = 0xFFFFFFFFu32 as i32;
        box_blur(&mut pixels, 9, 9, 1, 1);
        assert_eq!(pixels[4 * 9 + 4] & 0xFF, (255 + 4) / 9);
        assert_eq!(pixels[3 * 9 + 3] & 0xFF, (255 + 4) / 9);
        assert_eq!(pixels[0] & 0xFF, 0);
        assert!(pixels.iter().all(|&p| (p as u32) >> 24 == 0xFF));
    }

    #[test]
    fn ignores_short_buffers() {
        let mut pixels = vec![1i32; 3];
        box_blur(&mut pixels, 4, 4, 1, 1);
        assert_eq!(pixels, vec![1, 1, 1]);
    }
}
