<div align="center">

# MyTube

### A YouTube and YouTube Music client for Android.

**MyTube is a fork of [Flow](https://github.com/Flow-Tube/Flow) by [A-EDev](https://github.com/A-EDev).**
Nearly everything here, from the player to the on-device recommendation engine, is Flow's work.
MyTube changes the look and some behaviour on top of it.

Android 8.0+ · GPL-3.0

</div>

---

## About this fork

MyTube follows Flow's `main` branch and adds its own changes on top:

- **New music player**, ported from [OpenTune](https://github.com/justshivv/Opentune): its title row, lyrics preview under the title, and controls
- **New look**: a floating navigation dock, a You tab, colour palettes for the theme, launcher icon and splash screen
- **Reworked settings, search and onboarding**
- **Sign-in with your YouTube account**: MyTube asks you to sign in, and syncs with your account
- **Simpler Home and Shorts**: no Continue Watching shelf, and a cleaner Shorts overlay

Code taken from OpenTune lives under `app/src/main/java/com/opentune/` and keeps its original notice in each file.
Changes there are marked `MyTube:`.

Because of the sign-in, MyTube does not keep Flow's promise of using YouTube without an account.
If that matters to you, use [Flow](https://github.com/Flow-Tube/Flow) instead.

MyTube is not affiliated with Flow or its developer. Please report MyTube bugs here, not to Flow.

---

## Features (from Flow)

### Video
- Playback through Media3 / ExoPlayer with quality switching
- SponsorBlock, DeArrow and Return YouTube Dislike
- Background playback, Picture-in-Picture and casting
- Playback speed, chapters, gesture controls and customisable subtitles
- Downloads, and resuming where you left off

### Music
- Dedicated music player with a queue, shuffle and repeat
- Synced lyrics
- Tracks from YouTube Music
- A mini player that follows you around the app

### Recommendations (FlowNeuro)
- The recommendation engine runs on your device, not on a server
- Learns from what you watch, skip, like and search for
- Mixes in new topics so your feed doesn't collapse into the same few
- Shows what it knows about you, and lets you export, import or wipe it

### Other
- No ads
- Imports subscriptions and history from NewPipe

---

## Building

```powershell
.\gradlew.bat :app:assembleGithubRelease
```

There are two flavours: `github`, with Discord Rich Presence, and `foss`, without it. Neither checks for updates.
Release signing reads `release.keystore` from the project root and its passwords from `local.properties`.
Without a keystore, the build produces an unsigned APK.

---

## Credits

- **[Flow](https://github.com/Flow-Tube/Flow)** by **[A-EDev](https://github.com/A-EDev)**, the app MyTube is built from. If you like MyTube, consider [supporting Flow](https://opencollective.com/flow-tube).
- **[OpenTune](https://github.com/justshivv/Opentune)** by **justshivv**, source of the music player MyTube ports.

Flow itself thanks these projects, which MyTube relies on through it:

- **[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)** and **[NewPipe](https://github.com/TeamNewPipe/NewPipe)**
- **[PipePipe](https://codeberg.org/NullPointerException/PipePipe)** and the [PipePipe developer docs](https://priveetee.github.io/Docs-PipePipe/)
- **[Metrolist](https://github.com/MetrolistGroup/Metrolist)**
- **[LibreTube](https://github.com/LibreTube/LibreTube)**
- **[ExoPlayer / Media3](https://github.com/androidx/media)**, **[Jetpack Compose](https://developer.android.com/jetpack/compose)** and **[Material Design 3](https://m3.material.io/)**

---

## License

MyTube is free software under the **GNU General Public License v3 (GPLv3)**, the same license as Flow and OpenTune. See [License](License).

- Flow: **Copyright © 2025-2026 A-EDev**
- OpenTune code: copyright its authors, GPL-3.0-or-later
- MyTube changes: **Copyright © 2026 OpenNestDev**

Any project that uses this code, including the `FlowNeuroEngine` algorithm, must also be open source under the GPLv3.
