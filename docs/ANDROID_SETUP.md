# Android Setup Guide

1. Open the repository root in Android Studio (JDK 17, Android SDK 36, minSdk 26).
2. Run unit & Robolectric tests: `./gradlew :app:testDebugUnitTest`
3. Build Debug APK: `./gradlew assembleDebug`
4. By default on first launch without a server URL, the app runs in **labeled Local Demo Mode** with local Room persistence.
5. To connect the live FastAPI backend, open **Settings -> Network & Backend Server** and enter your HTTPS backend URL.
