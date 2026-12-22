# Image Creator

Image Creator is an offline photo editor for Android and web browsers. Make a collage or story from two to nine photos and export it as a high-resolution JPG.

## Features

- **Collage Creator** offers columns, rows, a grid, and a two-photo 60/40 layout. Photos stay in separate slots.
- **Story Creator** defaults to 9:16 and offers four overlapping tilt layouts. Add individual stickers or scatter five at once. Drag stickers and a custom text banner into place. The saved JPG includes the decorations.
- **Photo controls** include fit, crop, zoom, and rotation. Tap a thumbnail to edit a photo, drag it to change the order, or drag the photo in the preview to reposition it.
- **Canvas controls** include square, portrait, landscape, story, and wide formats. Adjust spacing with **Border**. Under **Background color**, choose white, cream, warm beige, blush pink, petal pink, butter yellow, vanilla yellow, or **Custom**.

Photos are processed on your device. On Android, select photos using the system photo picker, then save to `Pictures/Image Creator` or use **Save & share**.

## Android

Image Creator requires Android 10 or later. Build it with JDK 17 and Android SDK 35 using Android Studio, or run `./gradlew assembleDebug` from the repository root. On Windows, run `gradlew.bat assembleDebug`.

Version 2.3 has version code 7. To update an existing installation, build an APK with the application ID `com.wags058.collagectrl`, the same signing certificate as the installed app, and a higher version code.

### Updating

1. Save any work you want to keep, then tap **Update**.
2. If prompted, select `Image Creator.apk` from Google Drive or Downloads. If the file provider grants ongoing access, future checks use that same file.
3. Confirm the installation when Android prompts you. If Android asks, allow Image Creator to install the update.

For a Drive-based update, replace the APK in place so the app keeps using the saved file link.

## Web

Open `web/index.html` in a modern browser. Use **Save JPG** to download the image. **Share** appears when the browser supports sharing files. **Update** opens the GitHub repository.
