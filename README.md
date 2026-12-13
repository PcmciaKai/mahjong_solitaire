# Mahjong Solitaire

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-Support%20me-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/pcmciakai)

Classic Mahjong Solitaire designed for a smooth, clean and relaxing experience on phones, tablets and even desktop. Completely offline, with no ads and no interruptions.

## Features

- **Daily Challenge & Calendar Archive:** A new seed-based, guaranteed-solvable board every day. It is generated entirely offline from the calendar date so everyone worldwide plays the exact same layout and deal. Track your streak, catch up or replay past days in the monthly calendar archive.
- **48 Handcrafted Constellations in 2 Chapters:** Progress through *Foundations* and *Mastery* with 24 vertical phone-optimized layouts and 24 classic wide layouts for tablets, plus an interactive guided tutorial. Browse all boards with procedural silhouette previews and an *Uncompleted* filter.
- **Guaranteed Solvable Boards & Smart Dead-End Tools:** Every board has a verified path to completion. Early dead-end detection, solver-backed hints, and animated rewind to the last winnable position help you recover without frustration.
- **Tactile Visuals & Customization:** Choose from 9 traditional tile sets (Bone & Bamboo, Catalin, Celluloid, Melamine, Riichi, Acrylic, Wood, Jade, and Travel) with colourways, optional worn-tile patina, 4 table surfaces, warm lamp lighting, and light/dark/system themes.
- **Smooth Canvas Rendering & Controls:** Dynamic board scaling, pinch-to-zoom and pan, adjustable animation speed, optional timer, unlimited undo and reshuffle, and TalkBack screen reader support.
- **Audio, Haptics & Auto-Save:** Tactile tile sounds, pentatonic ambient background music, subtle haptic feedback, and automatic progress saving across sessions.

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="250"  alt="Screenshot 1"/>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" width="250"  alt="Screenshot 2"/>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg" width="250"  alt="Screenshot 3"/>
</p>

## Requirements

- Android 11 (API 30) or newer

## Building

The project uses Gradle with the included wrapper and requires JDK 17 or newer.

```sh
# Debug build
./gradlew assembleDebug

# Release build (unsigned)
./gradlew assembleRelease

# Run unit tests
./gradlew test
```

The APK is written to `app/build/outputs/apk/`.

## AI Disclosure

The majority of this project's source code was written with the help of AI tools. Because the code is largely AI-generated, it builds on the collective work of countless developers who share their knowledge openly — and it should give back in the same way. For this reason, this project is and must always remain open source.

The background music tracks were generated with AI ([Suno](https://suno.com), Pro plan) and are not human-composed. They are dedicated to the public domain (CC0 1.0).

## License & Asset Attributions

This project is open source under a multi-license structure:

- **Source Code:** [GNU General Public License v3.0 (GPLv3)](LICENSE) with [App Store Exception](NOTICE.md#app-store-exception-additional-permission-under-gplv3-section-7)
- **Tile Graphics:** [samoheen/mahjong-tiles](https://github.com/samoheen/mahjong-tiles) — Dedicated to Public Domain (CC0 1.0)
- **Sound Effects:** [Mahjong Sound Pack by T-STUDIO](https://t-studio-tst.itch.io/free-sound-mahjong-sound-pack) — Used with attribution (`みんなの創作支援サイトＴスタ`)
- **Background Music:** AI-generated with [Suno](https://suno.com) (Pro plan) — Dedicated to Public Domain (CC0 1.0)
- **Typography:** [Tomorrow](https://fonts.google.com/specimen/Tomorrow) by Tony de Marco & Monica Rizzolli — [SIL Open Font License 1.1](LICENSES/OFL-1.1-Tomorrow.txt)

See [LICENSE](LICENSE) for the full license text and [NOTICE.md](NOTICE.md) for details on the exception and asset attributions.
