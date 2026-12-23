# Gitakosha Android client

The native Android client lives in `apps/android`. It is a Kotlin and Jetpack Compose (Material 3) app initialized from the Android Kotlin boilerplate and branded with the shared design tokens.

## Project details

- **Application ID / namespace:** `org.gitakosha.android`
- **Theme:** generated into `org.gitakosha.theme` from `design/tokens.json` by `scripts/generate_theme.py`
- **Min SDK:** 29
- **Target / compile SDK:** 36
- **Java / JVM target:** 17
- **Kotlin:** 2.3.10
- **Android Gradle Plugin:** 8.13.2
- **Gradle wrapper:** 8.13

## Project structure

```
apps/android/
  app/src/main/java/org/gitakosha/android/
    MainActivity.kt
    data/
      ApiClient.kt          # Retrofit client and client headers
      GitakoshaApi.kt
      Models.kt
      VerseRepository.kt
    ui/
      App.kt                # Compose home screen and verse-of-the-day card
      HomeViewModel.kt
  app/src/main/java/org/gitakosha/theme/Theme.kt
  app/src/test/             # JVM unit tests
  app/src/androidTest/      # Instrumentation tests
```

The generated Compose theme is owned by `scripts/generate_theme.py`. Do not edit `Theme.kt` by hand; change `design/tokens.json` and run `python scripts/generate_theme.py`.

## API configuration

The client identifies itself as `gita-android` with `BuildConfig.CLIENT_ID` and sends the app version in `X-Client-Version` and `Accept: application/json`. Requests use `BuildConfig.API_BASE_URL`, which defaults to `https://api.gitakosha.org/`.

Override the API base URL for local development. The Android emulator reaches a host machine on `10.0.2.2`, so point the debug build at the local API:

```sh
cd apps/android
./gradlew --no-daemon --max-workers=1 :app:installDebug \
  -Pgitakosha.apiBaseUrl=http://10.0.2.2:8000/
```

On a physical device, run `adb reverse tcp:8000 tcp:8000` and use `http://127.0.0.1:8000/` instead. Debug builds allow cleartext traffic for local development; release builds do not.

## Build and run

Prerequisites are JDK 17 or 21 and the Android SDK (platform 36, build-tools 35.0.0, platform-tools). Create `apps/android/local.properties` with your SDK path (do not commit it):

```properties
sdk.dir=/path/to/Android/Sdk
```

Build the debug APK:

```sh
cd apps/android
./gradlew --no-daemon --max-workers=1 :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Install on a running emulator or device:

```sh
./gradlew --no-daemon --max-workers=1 :app:installDebug
adb shell am start -n org.gitakosha.android/.MainActivity
```

## Home-screen widgets

After installing the app, open the launcher’s widget picker and look for **Gitakosha**. Place **Open Gitakosha** on your home screen and tap it to open the reader. The **Quote of the day** widget opens the featured verse.

## Releases

Every push or merge to `main` runs the [Android release workflow](../.github/workflows/android-release.yml). It runs the release unit tests and lint, builds and signs the APK, and publishes it with a SHA-256 checksum on GitHub Releases. Each run uses the version code `GITHUB_RUN_NUMBER + 1` and publishes a tag named `android-<versionCode>` at the source commit. Running the workflow manually on `main` creates another version. Retrying the same run reuses its version and tag.

### APK signing setup

Create or use a permanent release key in a PKCS#12 keystore. Keep a backup of the keystore and passwords. Use the same signing key for every update to `org.gitakosha.android`. [Android app signing guide](https://developer.android.com/studio/publish/app-signing).

```sh
keytool -genkeypair -keystore gitakosha-release.p12 -storetype PKCS12 \
  -alias gitakosha -keyalg RSA -keysize 3072 -validity 10000
```

Set these repository Actions secrets before running a release. For PKCS#12, use the keystore password for both password secrets.

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Single-line Base64 of `gitakosha-release.p12` |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Key alias, such as `gitakosha` |
| `ANDROID_KEY_PASSWORD` | Key password |

### F-Droid repository on GitHub Pages

Create a separate repository-index key with alias `fdroid`.

```sh
keytool -genkeypair -keystore gitakosha-fdroid.p12 -storetype PKCS12 \
  -alias fdroid -keyalg RSA -keysize 3072 -validity 10000
```

Set `FDROID_REPO_KEYSTORE_BASE64` to the single-line Base64 of `gitakosha-fdroid.p12` and `FDROID_REPO_PASSWORD` to its password. Keep both keystores outside the Git repository. Enable the existing [GitHub Pages deployment](WEB.md#github-pages) and set its `WEB_API_BASE_URL` repository variable.

After a successful Android release, the Pages workflow publishes the signed F-Droid index at `<Pages URL>/fdroid/repo/`. The feed contains the newest APK by version code and uses the same app signature as GitHub Releases. Previous APKs remain attached to their GitHub releases. Add the feed URL in the F-Droid client to install or update Gitakosha from it. [F-Droid repository guide](https://f-droid.org/docs/Setup_an_F-Droid_App_Repo/).

### Public F-Droid catalog

The public `f-droid.org` catalog has its own review process. Submit a metadata merge request to `fdroiddata` after the first release. The repository includes [listing text](../fastlane/metadata/android/en-US/) and [package metadata](../distribution/fdroid/org.gitakosha.android.yml). Extend that metadata with a `Builds` entry using the release tag as `commit`, `apps/android/app` as `subdir`, `gradle: [yes]`, and `gradleprops` for `gitakosha.versionName` and `gitakosha.versionCode` from the release. Verify the bundled edition’s source-specific redistribution terms before submission. [F-Droid submission guide](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/) · [Dataset notice](../data/LICENSE).

## Tests

```sh
cd apps/android
./gradlew --no-daemon --max-workers=1 :app:testDebugUnitTest
```

Instrumentation tests require a booted emulator or connected device:

```sh
./gradlew --no-daemon --max-workers=1 :app:connectedDebugAndroidTest
```

## Client generation

Generated Kotlin API clients target `apps/android/build/generated/openapi/`. See the API guide for `make codegen-kotlin` and the OpenAPI Generator JAR.
