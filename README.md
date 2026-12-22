# Image Creator

Offline photo editor for Android and web browsers. Create and share JPGs from two to nine photos.

## Features

- **Collage Creator:** columns, rows, grid and two-photo 60/40 layouts. Photos never overlap.
- **Story Creator:** soft, cross, frame and hero tilt presets with overlapping cards; defaults to 9:16.
- Add and drag stickers or scatter five at once. Place a custom text banner anywhere on the story. Decorations are included in the saved JPG.
- Square, portrait, landscape, story and wide aspect ratios in both modes.
- Auto fit preserves the full image when a slot's aspect ratio differs substantially; closely matching collage slots can use a mild crop. Story auto fit preserves the full image inside each card (overlapping cards may cover edges).
- Select a photo and choose Full photo or Crop to fill, reposition, zoom, rotate or reorder.
- Customize borders, save high-resolution JPGs and share via Android.

Photos are processed locally. Android saves to Pictures/Image Creator.

## Android

Build with Android Studio, JDK 17 and Android SDK 35 or run `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`). Requires Android 10 or later.

Existing installation: keep the original application ID `com.wags058.collagectrl` and original signing key to upgrade. Version 2.2 has version code 6.

### Updating

Tap **Update**, choose the Image Creator APK from Google Drive or Downloads, and allow ongoing read access if the document provider supports it. The app checks package identity, signing certificate and version code before offering installation. Android requires explicit installation confirmation and may require enabling installation from this source. Future checks use the same saved document URI; publish future APKs by replacing the file in place, not creating a new Drive file. If access changes, choose the APK again. Save active drafts before installing.

## Web

Open `web/index.html` in a modern browser. The Update button opens the source repository for the latest web version. Save JPG and browser-supported file sharing are available.
