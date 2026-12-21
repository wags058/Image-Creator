# Collage Creator

A simple, offline photo collage editor for Android and web browsers. Create and share a JPG collage from two to nine photos.

## Features

- Column, row, grid, and two-photo 60/40 layouts
- Four layered collage presets: Tilt, Stack, Polaroid, and Spotlight with overlapping, rotated photo cards
- Square, portrait, landscape, story, and wide aspect ratios
- Reorder photos, adjust crops, zoom, rotate, and remove individual images
- Customize border width and color
- Save a high-resolution JPG or share it using your phone's share menu

Photos are processed locally using HTML Canvas. The Android app bundles the editor and uses Android's photo picker and MediaStore to save images to `Pictures/Collage Creator`.

## Android

Open the repository in Android Studio with JDK 17 and Android SDK 35. Run the `app` configuration on a device or emulator running Android 10 (API 29) or later.

To build a debug APK from the command line, run `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`). The APK is written to `app/build/outputs/apk/debug/`. For upgrades to a release, use the original signing key and increment the version code.

## Web

Open `web/index.html` in a modern browser, or serve it with `python -m http.server 8000 --directory web`. The browser version supports JPG download, and sharing is available on compatible browsers.

## Technology

Native Android Java and WebView, JavaScript, HTML Canvas, and CSS. No custom server or account is required.
