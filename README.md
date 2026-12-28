# FatiTube 0.6.0 — Stage 6 Video Engine Foundation

FatiTube is an Android video browser and local media manager. This build begins the Stage 6 engine rebuild while retaining the existing browser, download queue, local database and theme system.

## Stage 6 changes

- Adds `VideoEngine`, a conservative resolver for direct HTTPS media-file URLs (MP4, WebM, M4V, MOV, MP3, M4A, AAC, OGG, WAV and FLAC).
- Adds a native Media3/ExoPlayer screen for supported direct media links.
- Adds Play and Download actions to the browser's detected-media chooser.
- Keeps downloads local through the existing WorkManager-based download queue.
- Bumps app version to 0.6.0 (versionCode 7).
- Adds unit tests for direct-media URL validation.

## Important source/platform limitations

This engine does not extract media streams from YouTube, TikTok, Instagram or other platform pages. It does not bypass DRM, sign-in, paywalls, platform restrictions or advertising. YouTube pages continue to use the official website/player experience; this app cannot promise ad-free YouTube playback or a download button for YouTube videos. A direct media link is supported only when the source exposes an ordinary HTTPS media file and permits access/download.

## Build

Open the project in Android Studio with JDK 17 and Gradle 8.9 or run the included GitHub Actions workflow (`Build APK`). The workflow runs unit tests and assembles the debug APK.

## Stage 6.3 — Browser to FatiTube player
- Browser navigation to a supported direct HTTPS media file (MP4/WebM/M4V/MOV/MP3/M4A/AAC/OGG/WAV/FLAC) is routed to the in-app Media3 player.
- When a supported direct media file is detected in a page, the browser shows a media panel with quick Play and file-list actions.
- The file picker disables Play for unsupported or restricted platform URLs. Platform pages such as YouTube remain webpages; this app does not extract protected streams or bypass platform restrictions.
