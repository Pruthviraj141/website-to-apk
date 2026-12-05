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
| `youtube` | YouTube wrapper with native bottom miniplayer, swipe-down/up/dismiss gestures, Shorts support, auto-landscape fullscreen, `MediaSession` controls, and ad blocker |
| `ytmusic` | YT Music (`music.youtube.com`) single-WebView SPA wrapper with `WindowInsetsCompat` alignment, ad blocker, background/screen-off playback, and `MediaSession` lock-screen controls |
| `spotify` | Spotify wrapper with `MediaSession` lock-screen controls (Prev/Play-Pause/Next), headphone auto-pause, dark theme, and ad blocker |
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

## Features (`youtube` branch)

- Dual-WebView native bottom miniplayer (swipe down to minimize, tap/swipe up to expand, swipe sideways to close)
- Background & screen-off audio playback (`BackgroundPlaybackService` + `MediaSession` + smart `WakeLock`)
- Lock-screen & notification media controls (**Prev / Play-Pause / Next**) + headphone-disconnect auto-pause
- Auto-landscape fullscreen with notch cutout support + double-tap `±10s` seek
- YouTube Shorts vertical scrolling & active-video playback
- Built-in ad & promo blocker (`AdBlocker`)
- Google Sign-In support inside `WebView`
- Strict HTTPS (no SSL certificate bypass)
