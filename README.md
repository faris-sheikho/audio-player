# Audio Player

A privacy-first Android media player built with **Kotlin**, **Jetpack Compose** and **Media3 (ExoPlayer)**.

<p align="center">
  <img src="screenshots/1-player.jpg" width="19%" />
  <img src="screenshots/2-options.jpg" width="19%" />
  <img src="screenshots/3-menu.jpg" width="19%" />
  <img src="screenshots/4-favorites.jpg" width="19%" />
  <img src="screenshots/5-lockscreen.jpg" width="19%" />
</p>


## Features
- **Folder sections**: pick only the folders you want (Quran, songs, lessons...) — no full storage access
- **Background playback** with lock-screen / notification controls (MediaSessionService)
- **Sleep timer** with presets and custom minutes, plus gradual fade-out
- **Repeat modes**: off, repeat one, repeat all
- **A-B repeat with counter (memorization mode)**: loop a part N times, then continue
- **Resume** from the exact second you stopped
- Playback speed (0.75× – 2×), double-tap seek (5/10 s), fullscreen on rotation
- Search by name, video + audio support
- **Windows 11 inspired design**: glass windows, Fluent icons, Tajawal font
- **Favorites** tab for quick access across folders
- **File actions** (long-press or ⋮ menu): rename, hide from list, delete from phone
- Localized app name (English / Arabic)

## Privacy & security
- No broad storage permission: uses the **Storage Access Framework** — the app sees only the folders you choose
- Persisted URI grants are **released** when a folder is removed
- Only normal permissions (foreground media service, wake lock); no internet, no analytics
- Immutable PendingIntents

## Tech stack
Kotlin · Jetpack Compose (Material 3) · AndroidX Media3 (ExoPlayer, MediaSession) · DocumentFile · SharedPreferences

## Build
Open in Android Studio and run on a device (min SDK 24).

---
Built by [Faris Sheikho](https://github.com/faris-sheikho)
