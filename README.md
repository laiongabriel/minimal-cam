<p align="center">
  <img src="docs/icon.svg" alt="Minimal Cam icon" width="128">
</p>

<h1 align="center">Minimal Cam</h1>

<p align="center">
  <em>A quiet, open-source camera for Android.</em>
</p>

<p align="center">
  <a href="https://github.com/laiongabriel/minimal-cam/releases/latest"><img src="https://img.shields.io/github/v/release/laiongabriel/minimal-cam?style=flat-square&color=000000&label=release" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/laiongabriel/minimal-cam?style=flat-square&color=000000" alt="MIT License"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-000000?style=flat-square&logo=android&logoColor=white" alt="Android 10+">
  <img src="https://img.shields.io/badge/Kotlin-Compose-000000?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose">
</p>

<p align="center">
  <img src="docs/screenshots/camera.png" alt="Camera screen" width="160">
  &nbsp;
  <img src="docs/screenshots/video.png" alt="Video in the gallery" width="160">
  &nbsp;
  <img src="docs/screenshots/photo.png" alt="Photo in the gallery" width="160">
  &nbsp;
  <img src="docs/screenshots/settings.png" alt="Settings" width="160">
</p>

Minimal Cam is a small camera app built with Kotlin and Jetpack Compose. It gets out of the way: one screen, no accounts, no ads, no network access, and no tracking. Photos and videos are saved straight to your gallery in the `MinimalCam` folder.

English is the default language; Brazilian Portuguese is used automatically when the device is set to `pt-BR`.

## Why Minimal Cam exists

Minimal Cam started from frustration with Samsung's stock camera — especially the heavy forced smoothing in recent versions — and with third-party camera apps that felt cluttered, ugly, or unintuitive. The goal is a camera that is practical, simple, and intuitive, with image quality as the priority: on supported devices, including the Galaxy A57, it turns off the camera driver's edge enhancement and noise reduction (`EDGE_MODE` / `NOISE_REDUCTION_MODE = OFF`) so photos keep natural sensor detail instead of Samsung's over-processed look.

## Download

<p align="center">
  <a href="https://github.com/laiongabriel/minimal-cam/releases/download/v1.0.0/MinimalCam-1.0.0.apk">
    <img src="https://img.shields.io/badge/Download-MinimalCam--1.0.0.apk-000000?style=for-the-badge&logo=android&logoColor=white" alt="Download MinimalCam-1.0.0.apk">
  </a>
</p>

| Android | Package | Size |
| --- | --- | --- |
| 10 or newer (API 29+) | `com.laion.minimalcam` | ~4.3 MB |

You can also browse [all releases](https://github.com/laiongabriel/minimal-cam/releases) or build it yourself from source.

## Screenshots

The four screens above are captured on the Android Emulator using its virtual camera scene.

| | |
| --- | --- |
| **Camera** — one screen, the controls you need | **Photo** — zoom from 1× to 5×, double-tap 1× ↔ 2.5× |
| **Video** — poster and duration, opens in your system player | **Settings** — only the sizes and modes your camera supports |

## Features

- **Photo and video** with swipe gestures: drag vertically to switch between back and front cameras; drag horizontally to switch between photo and video.
- **Real camera hardware**: back, front, and ultrawide (auto-detected by field of view) plus only the photo and video sizes the device actually exposes.
- **Aspect ratios without hidden crops**: Full (screen ratio, when the camera offers a matching size), 9:16, 3:4, and 1:1 for photos; 9:16 and 3:4 for video.
- **Manual controls**: flash (back LED or front screen flash), 3/5/10-second timer, vertical exposure slider, tap to focus and meter, pinch to zoom, and grid overlays (3×3, 4×4, golden ratio).
- **Optional camera modes**: Auto HDR, night mode, Ultra HDR, stabilization, and 60 fps appear only when the camera reports support.
- **Photo during video** when the device can bind both use cases; the button hides itself when it cannot.
- **JPEG quality** 100%, 95%, 90%, or 85%; real video resolutions and frame rates with automatic fallback to 30 fps when needed.
- **Built-in gallery**: grid, filmstrip viewer, multi-select, share, delete, and zoom. Videos open in the external player via `ACTION_VIEW` — there is no built-in media player.
- **Portrait-first UI**: the app stays in portrait; when you rotate the phone, the camera icons follow gravity and photos/videos are saved in the matching orientation (3:4 becomes 4:3, 9:16 becomes 16:9).

## Privacy and permissions

- **No internet permission, no location, no analytics, no cloud backup.**
- **Camera** — requested when the app opens.
- **Microphone** — requested only when you switch to video; if denied, video records without audio.
- **Photos and videos** — requested when you open the gallery so older media from `MinimalCam` is visible. The Android 14 partial-access option is accepted.

Media is written through `MediaStore` to `Pictures/MinimalCam` and `Movies/MinimalCam`.

## Build from source

Requirements: JDK 17 and the Android SDK with API 37 (`compileSdk 37`, `buildToolsVersion 37.0.0`).

```powershell
# Compile, run lint, ktlint, and unit tests
.\gradlew.bat check

# Instrumented Compose UI tests (device or emulator connected)
.\gradlew.bat connectedDebugAndroidTest

# Debug APK
.\gradlew.bat assembleDebug

# Signed release APK + AAB staged with versioned names
.\gradlew.bat stageRelease
```

On macOS or Linux use `./gradlew` instead of `.\gradlew.bat`.

The staged release files are written to `app/build/outputs/staged/` as `MinimalCam-<version>.apk` and `MinimalCam-<version>.aab`.

Release signing reads `keystore.properties` and the keystore file it points to. Neither is committed to Git — see `.gitignore`. Without `keystore.properties`, Gradle produces an unsigned release build.

## Project layout

```text
app/src/main/java/com/laion/minimalcam/
├── CameraViewModel.kt      Camera state, CameraX binding, capture, video, settings
├── CameraSettings.kt       Settings model, real sizes, persistence, formatting
├── CaptureQuality.kt       ImageCapture setup for the chosen size and format
├── CameraSounds.kt         Shutter and video-start sounds
├── FrontPhotoMirror.kt     Mirrors front photos via EXIF (no JPEG re-encode)
├── Gallery*.kt             MediaStore queries and gallery actions
├── MainActivity.kt         Camera permission and Compose entry point
└── ui/                     Compose screens and components (camera, settings, gallery, theme)
app/src/test/               Unit tests
app/src/androidTest/        Compose UI tests
docs/                       README icon and screenshots
```

## Compatibility

Developed and tested on a Samsung Galaxy A57 (SM-A576B) running Android 17, and exercised on an Android 15 emulator. Hardware-dependent features vary by device and manufacturer: lenses, HDR, night mode, Ultra HDR, stabilization, 60 fps, and photo during video are enabled only when the camera advertises them.

## Credits

- **Archivo** font — SIL Open Font License 1.1 (`licenses/Archivo-OFL.txt`).
- AOSP camera sounds (`camera_click.ogg`, `video_record.ogg`) — Apache License 2.0 (`THIRD_PARTY_NOTICES.md`).
- Camera glyph based on `photo-camera-svgrepo-com.svg` from SVG Repo.
- Built with AndroidX, Jetpack Compose, CameraX, Coil, and ExifInterface.

## License

Source code is available under the [MIT License](LICENSE). Third-party components keep their own terms listed above and in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
