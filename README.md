# Chess Review (Android)

An Android app for reviewing completed chess games and studying practice positions with a local Stockfish engine.

## Download

[![Download Android APK](https://img.shields.io/badge/Download-Android%20APK-brightgreen?logo=android)](https://github.com/Dreamhacker-Fear/Chess-overlay/actions/runs/48645281481)

Open the successful GitHub Actions run above, scroll to **Artifacts**, and download **chess-review-debug-arm64**. Extract the ZIP file, then install the APK on an ARM64 Android device.

> This is a debug build. GitHub Actions artifacts are temporary and may expire; check the latest successful run on the [Actions page](https://github.com/Dreamhacker-Fear/Chess-overlay/actions) if this download is no longer available.

## Features

- Native chessboard rendered from FEN positions
- Load FEN positions
- Import PGN games and step through moves
- Previous / Next move navigation
- Local Stockfish 18 analysis
- Evaluation readout and best-move arrow
- Draggable floating Study Mode overlay with close control
- Quick actions to open Chess Review or start board recording for later

## Build

Open the repository in Android Studio, allow Gradle sync, then choose **Build > Build APK(s)**.

The GitHub Actions workflow builds the Android ARM64 debug APK and publishes it as a workflow artifact.

## Intended use

This app is for post-game analysis and study positions. Engine hints are not intended for use during active online matches.
