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
