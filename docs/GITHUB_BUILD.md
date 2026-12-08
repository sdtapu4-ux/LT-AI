# GitHub Actions APK Build

- Workflow: `.github/workflows/android-build.yml`
- Runs `./gradlew testDebugUnitTest`, `./gradlew lintDebug`, and `./gradlew assembleDebug` on `ubuntu-latest`.
- Uploads `LT-AI-debug-apk` artifact automatically without production secrets.
- Optional signed release job triggers via `workflow_dispatch` when `ANDROID_KEYSTORE_BASE64`, `ANDROID_STORE_PASSWORD`, and `ANDROID_KEY_PASSWORD` secrets are configured.
