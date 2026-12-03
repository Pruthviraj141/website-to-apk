# Website to APK

Lightweight, reusable Website-to-APK generator using native Android `WebView` and GitHub Actions. No local Android Studio, SDK, Java, Gradle, or Node.js required.

## Usage

1. Go to **Actions** → **Website to APK** → **Run workflow**.
2. Enter:
   - **website_url**: HTTPS URL of the website (default: `https://blucare.65-0-74-235.sslip.io/`)
   - **app_name**: Android application name (default: `BluCare`)
   - **package_name**: Android package name (default: `com.blucare.app`)
3. Wait for the workflow to complete and download the **Android-APK** artifact.

## Features

- Full-screen native `WebView` respecting system bars
- JavaScript, DOM storage, and persistent cookies
- Back button navigation
- Runtime permissions for GPS location, camera, microphone, and file upload
- Top loading progress bar and offline retry screen
- Strict HTTPS (no SSL certificate bypass)

