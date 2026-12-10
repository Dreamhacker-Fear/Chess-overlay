# Chess Review (Android)

An Android app starter for reviewing completed chess games and practice positions.

## Current status

Version 0.1.0 is a project scaffold. It currently provides:
- A native Android screen
- A text area for pasting FEN or PGN
- Basic input feedback

Not implemented yet:
- Chess board rendering and move navigation
- PGN/FEN validation and parsing
- Stockfish engine integration
- Evaluation bar, best-move arrows, and variations
- APK release artifact

The app is for post-game analysis and study positions, not live move assistance during online games.

## Build

Open this repository in Android Studio (Giraffe or newer), allow Gradle sync, then choose **Build > Build APK(s)**.

The GitHub Actions workflow also attempts a debug APK build on pushes and pull requests.
