# Website to APK

Lightweight, reusable Website-to-APK generator using native Android `WebView` and GitHub Actions. No local Android Studio, SDK, Java, Gradle, or Node.js required.

## Live Downloads (GitHub Pages & Releases)

- **Download Page**: https://pruthviraj141.github.io/website-to-apk/
- **Release v1.0**: https://github.com/Pruthviraj141/website-to-apk/releases/tag/v1.0
  - [YouTube.apk](https://github.com/Pruthviraj141/website-to-apk/releases/download/v1.0/YouTube.apk)
  - [Spotify.apk](https://github.com/Pruthviraj141/website-to-apk/releases/download/v1.0/Spotify.apk)

## Repository Branches

| Branch | Purpose |
| --- | --- |
| `main` | Clean, reusable Website-to-APK base |
| `youtube` | YouTube wrapper with ad/promo blocking, swipe-to-minimize, landscape fullscreen, and scroll preservation |
| `spotify` | Spotify wrapper with `MediaSession` lock-screen controls (Prev/Play-Pause/Next), `AudioFocus`, headphone auto-pause, dark theme, and ad blocker |
| `gh-pages` | Static HTML download page hosted on GitHub Pages |

## How to Build a New APK

1. Open **Actions** &rarr; **Website to APK** &rarr; **Run workflow**.
2. Select the branch (`main`, `youtube`, or `spotify`) in **Use workflow from**.
3. Enter:
   - **website_url**: HTTPS URL of the website
   - **app_name**: Android application name
   - **package_name**: Unique Android package name (e.g., `com.example.app`)
   - **ad_blocker**: Enable built-in ad/tracker blocker (`true`/`false`)
   - **background_playback**: Keep media playing when app is switched or screen is off (`true`/`false`)
4. Download the **Android-APK** (`Website.apk`) artifact when the run completes.

## Features

- Full-screen native `WebView` respecting system bars (`fitsSystemWindows`)
- JavaScript, DOM storage, and persistent cookies (`CookieManager`)
- Background & screen-off playback (`BackgroundPlaybackService` + `MediaSession` + `PARTIAL_WAKE_LOCK`)
- Lock-screen & notification media controls (**Prev / Play-Pause / Next**)
- Automatic pause on phone calls (`AudioManager` focus) and headphone/Bluetooth disconnect (`ACTION_AUDIO_BECOMING_NOISY`)
- Runtime permissions for GPS location, camera, microphone, and file upload
- Top loading progress bar and offline retry screen
- Strict HTTPS (no SSL certificate bypass)
