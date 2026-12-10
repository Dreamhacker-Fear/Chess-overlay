# Chess Review (Android)

An Android app for reviewing completed chess games and studying practice positions with a local Stockfish engine.

## Download

[![Download Android APK](https://img.shields.io/badge/Download-Android%20APK-brightgreen?logo=android)](https://github.com/Dreamhacker-Fear/Chess-overlay/releases/download/build-35/app-debug.apk)

Download build 35 directly using the button above, then install it on an ARM64 Android device. See [all releases](https://github.com/Dreamhacker-Fear/Chess-overlay/releases) for previous builds.

> This is a debug build. GitHub Actions artifacts are temporary and may expire; check the latest successful run on the [Actions page](https://github.com/Dreamhacker-Fear/Chess-overlay/actions) if this download is no longer available.

## Features

- Native chessboard rendered from FEN positions
- Load FEN positions
- Import PGN games and step through moves
- Previous / Next move navigation
- Local Stockfish 18 analysis
- Evaluation readout and best-move arrow
- Draggable floating Study Mode overlay with minimize, restore, and close controls
- Quick actions to open Chess Review or start board recording
- Experimental on-device OCR that attempts to read the last move from visible chess notation and display it in the floating panel

## Build

Open the repository in Android Studio, allow Gradle sync, then choose **Build > Build APK(s)**.

The GitHub Actions workflow builds the Android ARM64 debug APK and publishes it as a direct release download. The move-reading OCR is experimental and has not yet been verified across different phones, screen layouts, or Chess.com views.

## Intended use

This app is for post-game analysis and study positions. Engine hints are not intended for use during active online matches.
