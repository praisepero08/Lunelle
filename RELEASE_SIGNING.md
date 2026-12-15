# Google Play Release Signing Setup (Lunelle)

Your project (`app/build.gradle.kts`) is already configured to sign release builds using:
- `KEYSTORE_PATH` (defaults to `my-upload-key.jks` in the project root)
- `STORE_PASSWORD`
- `KEY_PASSWORD`
- Key alias: `upload`

Never commit your `.jks` keystore file or passwords to Git.

## 1. Create your upload keystore (once, locally)

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

Save `my-upload-key.jks` and your passwords in a secure password manager.

## 2. Build locally (optional)

```bash
# Release-signed AAB for Google Play Console
KEYSTORE_PATH="$PWD/my-upload-key.jks" \
STORE_PASSWORD="your-store-password" \
KEY_PASSWORD="your-key-password" \
./gradlew :app:bundleRelease

# Debug APK for direct installation on Android phones
./gradlew :app:assembleDebug
```

Outputs:
- Play Store AAB: `app/build/outputs/bundle/release/app-release.aab`
- Test APK: `app/build/outputs/apk/debug/app-debug.apk`

## 3. Configure GitHub Actions Secrets (automatic CI builds)

In your GitHub repository under **Settings → Secrets and variables → Actions**, add:
1. `UPLOAD_KEYSTORE_BASE64`: output of `base64 -w 0 my-upload-key.jks` (or `base64 -i my-upload-key.jks` on macOS)
2. `STORE_PASSWORD`: your keystore password
3. `KEY_PASSWORD`: your `upload` key password

When these three secrets exist, `.github/workflows/android-build.yml` automatically produces:
- `<repo>-debug-build-<run_number>.apk` (direct phone install)
- `<repo>-release-signed-<run_number>.aab` (Play Store upload)
