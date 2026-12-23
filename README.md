# Painto 1.2.0 — Fresh GitHub project

Painto is a native Android drawing-app starter project.

## Included and implemented in this version

- Android 8.0 (API 26) and newer.
- Phone and tablet layouts (responsive full-screen canvas).
- Open images through Android's document picker.
- Import images at their decoded pixel dimensions without resizing.
- Export artwork as PNG.
- Transparent document background.
- Pencil and eraser.
- Straight line, rectangle, and oval tools.
- Color swatches and adjustable brush size.
- Undo and redo for drawing operations.
- Two-finger pinch-to-zoom and two-finger pan.
- Zoom from 25% to 12,800% of fit-to-screen.
- Hide toolbar and restore it with a small top-left menu button.
- GitHub Actions workflow to build and upload a debug APK.

## Important image fidelity note

The app decodes images into Android `ARGB_8888` bitmaps. It preserves decoded pixel width and height and does not resize images merely to fit the screen. PNG export is lossless for the app's 8-bit-per-channel working bitmap. This version does **not** promise preservation of 16-bit PNG channel precision, all embedded ICC metadata, or every advanced PNG feature.

## Not yet implemented

This is a functional starter editor, not yet a complete Microsoft Paint replacement. Features discussed for later milestones but not included in this build are text insertion, flood fill, freeform selection, crop, resize, rotate, flip, copy/paste, layers, spray paint, custom color dialog, and stylus pressure support.

## Build the APK using GitHub only

1. Create a new GitHub repository named `Painto`.
2. Extract this ZIP on your computer.
3. Open the extracted `painto` folder.
4. Upload the **contents** of `painto` to the root of the GitHub repository (not the outer `painto` folder itself).
5. Confirm the repository root contains `app`, `.github`, `build.gradle.kts`, `settings.gradle.kts`, and `gradle.properties`.
6. Commit the upload to the `main` branch.
7. Open the **Actions** tab. The `Build Painto APK` workflow should start automatically. You can also select it and click **Run workflow**.
8. When the run succeeds, open it and download the `Painto-debug-apk` artifact.
9. Extract the downloaded artifact ZIP. It contains `app-debug.apk`.

## Build configuration

- JDK: 17
- Gradle: 8.9 (installed by GitHub Actions)
- Android Gradle Plugin: 8.7.3
- Kotlin Gradle Plugin: 2.0.21
- Compile SDK: 35
- Minimum SDK: 26
- JVM target: 17
