<img src="logo/Banner.png" alt="Sound-To-Haptics banner" width="100%" />

<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="logo/logo.png">
  <source media="(prefers-color-scheme: light)" srcset="logo/logo.png">
  <img alt="Sound-To-Haptics Logo" src="logo/logo.png" width="180">
</picture>

# Sound-To-Haptics

<p>
  <img alt="GitHub Downloads" src="https://img.shields.io/github/downloads/RNDMBG/Sound-To-Haptics/total?color=brightgreen&style=for-the-badge" />
  <img alt="GitHub Stars" src="https://img.shields.io/github/stars/RNDMBG/Sound-To-Haptics?style=for-the-badge" />
  <img alt="GitHub Forks" src="https://img.shields.io/github/forks/RNDMBG/Sound-To-Haptics?style=for-the-badge" />
  <img alt="GitHub Issues" src="https://img.shields.io/github/issues/RNDMBG/Sound-To-Haptics?style=for-the-badge" />
  <img alt="GitHub License" src="https://img.shields.io/github/license/RNDMBG/Sound-To-Haptics?style=for-the-badge" />
  <img alt="Android" src="https://img.shields.io/badge/Platform-Android-green?style=for-the-badge" />
  <img alt="Min SDK" src="https://img.shields.io/badge/Android%20SDK-28%2B-blue?style=for-the-badge" />
</p>

<p><b>Sound-To-Haptics is an Android application that converts any audio into haptic feedback by generating Android-compatible haptic audio files.</b></p>

</div>

<br>

> [!WARNING]
> **Disclaimer**
>
> Please do not use any type of music/audio that has heavy bass drops or a lot of overlapping beats, it could cause major damages to your device's haptic motor. If you do not follow this then any damage caused to your device is completely on you and not on the application nor anybody who is affiliated to this project. You have been warned.

<br>

## Features

- Convert MP3 files into Android-compatible haptic tracks using the OGG Haptic support.
- Automatic audio conversion using FFmpeg.
- Synchronized haptic playback using the Haptics Labs Kotlin Library.
- Comes with the BitChord YouTube Music client pre-bundled, so you can stream songs and feel them as haptics.

## How It Works

Sound-To-Haptics combines two libraries:

<table>
<tr>
<td width="50%" valign="top">

FFmpeg converts MP3 audio into an OGG file while embedding the required "ANDROID_HAPTIC" metadata.

</td>
<td width="50%" valign="top">

The Haptics Labs Kotlin Library plays the generated haptic track alongside the audio, allowing compatible Android devices to reproduce synchronized tactile feedback.

</td>
</tr>
</table>

## Rust

Sound-To-Haptics runs its heaviest operations in a small native Rust library, while the interface, player and haptics engine stay in Kotlin.

<table>
<tr>
<td width="50%" valign="top">

**What runs in Rust**

* Transient mode's drum separation: the spectrogram FFTs and drum-track rebuild, spread across all CPU cores
* Artwork blur behind the player

</td>
<td width="50%" valign="top">

**How it fits in**

* Source lives in [`rust/sth-native`](rust/sth-native)
* Gradle compiles it with the Android NDK and packs it into the app on every build
* Output is bit-for-bit identical to the Kotlin version, and the app falls back to Kotlin if the library can't load

</td>
</tr>
</table>

> [!TIP]
> To build with Rust, install [Rust](https://rustup.rs) with the `aarch64-linux-android` target, plus Android NDK `27.2.12479018`. Without Rust the app still builds and uses the Kotlin code.

## Device Compatibility

Sound-To-Haptics requires an Android device that supports Android's haptic playback framework.

## Requirements

- Android device with a supported haptic actuator.
- Android version that supports haptic-enabled OGG playback (preferably Android 11 and up).

> [!NOTE]
> Compatibility depends on the manufacturer, not all of the devices written down on the list below have been tested, but from what is known, these devices should work. The list bellow is carefully edited everyday to ensure it stays up-to-date.

## Supported Devices

<details>
<summary><b>Google Pixel</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Pixel 6 | Pixel 6 Pro | Pixel 6a *(tested)* |
| Pixel 7 | Pixel 7 Pro | Pixel 7a |
| Pixel Fold | Pixel Tablet | Pixel 8 |
| Pixel 8 Pro *(tested)* | Pixel 8a | Pixel 9 |
| Pixel 9 Pro | Pixel 9 Pro XL | Pixel 9 Pro Fold |
| Pixel 10 | Pixel 10 Pro | Pixel 10 Pro XL |
| Pixel 10 Pro Fold |  |  |

</details>
<details>
<summary><b>Samsung</b> &nbsp;·&nbsp; <b>Galaxy S Series</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Galaxy S21 | Galaxy S21+ | Galaxy S21 Ultra |
| Galaxy S22 | Galaxy S22+ | Galaxy S22 Ultra |
| Galaxy S23 | Galaxy S23+ | Galaxy S23 Ultra |
| Galaxy S24 *(tested)* | Galaxy S24+ | Galaxy S24 Ultra |
| Galaxy S25 | Galaxy S25+ | Galaxy S25 Ultra |
| Galaxy S26 | Galaxy S26+ | Galaxy S26 Ultra |

> [!CAUTION]
> **ANY SAMSUNG FE EDITION WILL NOT WORK**

</details>
<details>
<summary><b>Galaxy Z Series</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Galaxy Z Fold5 *(tested)* | Galaxy Z Fold6 | Galaxy Z Fold7 *(tested)* |
| Galaxy Z Fold8 | Galaxy Z Fold8 Ultra *(tested)* | Galaxy Z Flip6 |
| Galaxy Z Flip7 |  |  |

</details>
<details>
<summary><b>Galaxy A Series</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Galaxy A55 *(limited)* | Galaxy A56 *(limited)* |  |

</details>
<details>
<summary><b>Galaxy XCover</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Galaxy XCover7 *(limited)* |  |  |

</details>
<details>
<summary><b>OnePlus</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| OnePlus 9 *(limited)* | OnePlus 9 Pro | OnePlus 10 *(limited)* |
| OnePlus 10 Pro | OnePlus 10T *(limited)* | OnePlus 11 |
| OnePlus 12 | OnePlus 12R *(limited)* | OnePlus 13 |
| OnePlus 13R *(limited)* | OnePlus Open |  |

</details>
<details>
<summary><b>OPPO</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Find X5 *(limited)* | Find X5 Pro | Find X6 *(limited)* |
| Find X6 Pro | Find X7 | Find X7 Ultra |
| Find X8 | Find X8 Pro | Find X8 Ultra |
| Find N3 | Find N5 |  |

</details>
<details>
<summary><b>Vivo</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| X90 *(limited)* | X90 Pro | X90s |
| X100 | X100 Pro | X100 Ultra |
| X200 | X200 Pro | X200 Ultra |
| X Fold3 | X Fold3 Pro |  |

</details>
<details>
<summary><b>Xiaomi</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Xiaomi 12 *(limited)* | Xiaomi 12 Pro | Xiaomi 13 |
| Xiaomi 13 Pro | Xiaomi 13 Ultra | Xiaomi 14 |
| Xiaomi 14 Pro | Xiaomi 14 Ultra | Xiaomi 15 |
| Xiaomi 15 Pro | Xiaomi 15 Ultra | MIX Fold 3 |
| MIX Fold 4 | MIX Flip |  |

</details>
<details>
<summary><b>Redmi</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Redmi K60 Pro | Redmi K70 | Redmi K70 Pro |
| Redmi K80 | Redmi K80 Pro |  |

</details>
<details>
<summary><b>POCO</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| POCO F5 Pro | POCO F6 | POCO F6 Pro |
| POCO F7 | POCO F7 Pro | POCO F7 Ultra |

</details>
<details>
<summary><b>ASUS</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Zenfone 10 | ROG Phone 6 | ROG Phone 6 Pro |
| ROG Phone 7 | ROG Phone 7 Ultimate | ROG Phone 8 |
| ROG Phone 8 Pro | ROG Phone 9 | ROG Phone 9 Pro |

</details>
<details>
<summary><b>Sony</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Xperia 1 III | Xperia 1 IV | Xperia 1 V |
| Xperia 1 VI | Xperia 5 III | Xperia 5 IV |
| Xperia 5 V | Xperia 10 V *(limited)* | Xperia 10 VI *(limited)* |

</details>
<details>
<summary><b>Motorola</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Edge 30 Ultra | Edge 40 *(limited)* | Edge 40 Pro |
| Edge 50 Pro | Edge 50 Ultra | Edge 60 Pro |
| Razr 40 Ultra | Razr 50 Ultra | Razr 60 *(limited)* |
| Razr 60 Ultra |  |  |

</details>
<details>
<summary><b>HONOR</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Magic4 Pro | Magic5 Pro | Magic5 Ultimate |
| Magic6 Pro | Magic6 Ultimate | Magic7 Pro |
| Magic V2 | Magic V3 | Magic Vs |
| Magic V Flip |  |  |

</details>
<details>
<summary><b>Nothing</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Phone (1) | Phone (2) | Phone (2a) |
| Phone (3) | Phone (3a) | Phone (3a Pro) |

</details>
<details>
<summary><b>CMF</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| CMF Phone 1 *(limited)* |  |  |

</details>
<details>
<summary><b>Realme</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| GT 2 Pro | GT 5 Pro | GT 6 |
| GT 7 | GT 7 Pro |  |

</details>
<details>
<summary><b>iQOO</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| iQOO 11 | iQOO 12 | iQOO 13 |
| iQOO Neo9 Pro | iQOO Neo10 Pro |  |

</details>
<details>
<summary><b>Nubia</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Z60 Ultra | Z70 Ultra | RedMagic 8 Pro |
| RedMagic 9 Pro | RedMagic 10 Pro |  |

</details>
<details>
<summary><b>Meizu</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Meizu 20 Pro | Meizu 21 | Meizu 21 Pro |

</details>
<details>
<summary><b>Lenovo</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| Legion Y90 |  |  |

</details>
<details>
<summary><b>Sharp</b></summary>

| &nbsp; | &nbsp; | &nbsp; |
|:---|:---|:---|
| AQUOS R8 | AQUOS R9 |  |

</details>

> **Note:** Devices marked as ***(limited)*** may be subject to OEM restrictions or may not support Google's Haptic Playback system.

## Q&A

<details open>
<summary><b>Is it safe?</b></summary>

Yep! You can view the full source-code and clone it to build your own client if you want.

</details>

## Credits

This project wouldn't be possible without the people and libraries that helped make it happen <3.

<table>
<tr>
<td width="50%" valign="top">

### Libraries and Projects

* **HapticLabs Kotlin Library** — Haptic playback functionality
* **Google Haptic Audio / Haptic Playback Library** — Haptic playback and audio to haptic integration
* **FFmpeg** — Audio processing and conversion
* **BitChord** — YouTube Music client pre-bundled with the app, huge credits for their source code helping this app be possible.

</td>
<td width="50%" valign="top">

### People

* **MavrikSB** — Current developer
* **kon39892-svg** — README revisor
* **ConsciousBone** — Device testing
* **Claude** — Trained AI Stem Splitter on multiple audio files downloaded with CC0 license

</td>
</tr>
</table>
