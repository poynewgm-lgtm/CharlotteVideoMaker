# Charlotte Video Maker — Prototype 0.1

This is an Android project scaffold for OPPO A17 / Android 12.

## What this prototype does
- Lets the user pick up to 50 source videos.
- Lets the user pick up to 50 voice recordings.
- Lets the user pick up to 50 PNG overlays.
- Lets the user pick one product image.
- Counts the selected files and checks whether the input set is complete.

## Important
This is NOT the finished video editor. It does not yet composite images, replace audio,
adjust brightness, randomize pairings, or export MP4. Those features must be implemented
and tested in later versions before relying on it for affiliate publishing.

## Build APK without a PC
1. Create a GitHub account and a new repository.
2. Upload the contents of this folder to the repository (not the outer folder).
3. Open the repository's Actions tab.
4. Run "Build Charlotte Video Maker APK" (or push to the main branch).
5. Download the `CharlotteVideoMaker-debug` artifact from the completed workflow.
6. Extract the APK and install it on the OPPO A17. Android may ask permission to install
   apps from the browser or file manager.

## Technical notes
- Package: com.charlotte.videomaker
- minSdk: 23
- targetSdk: 35
- Build: Android Gradle Plugin 8.7.3 / Kotlin 2.0.21 / Gradle 8.9
- Uses Android document pickers, so no broad storage permission is requested.
