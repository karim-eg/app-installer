<p align="center">
  <img src="docs/icon.png" width="112" alt="App Installer icon">
</p>

<h1 align="center">App Installer</h1>

<p align="center">
  Install APK, XAPK, APKS, APKM and AAB files that are already on your phone.<br>
  No computer, no adb, no Play Store.
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.karim_eg.apkInstaller">
    <img src="https://img.shields.io/badge/Google_Play-Download-3DDC84?logo=googleplay&logoColor=white" alt="Get it on Google Play">
  </a>
  <img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 7.0 and up">
  <img src="https://img.shields.io/badge/Kotlin-Compose_Multiplatform-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin Compose Multiplatform">
</p>

## Screenshots

| Pick a file | AAB converted on the phone | Package details before install | Settings |
|:--:|:--:|:--:|:--:|
| <img src="docs/screenshots/01-install.png" width="200" alt="Install tab"> | <img src="docs/screenshots/02-aab-converted.png" width="200" alt="AAB converted to an APK"> | <img src="docs/screenshots/03-apk-details.png" width="200" alt="Package details"> | <img src="docs/screenshots/04-settings.png" width="200" alt="Settings"> |

## What it does

- **Reads the file first.** Before anything installs you see the app name, package name, version, size and how many permissions it asks for.
- **Split packages work.** XAPK, APKS and APKM files install as one session, and the app picks the split APKs that match this phone's CPU, screen density and language.
- **AAB on the phone.** An `.aab` bundle is turned into one signed APK on the device, with no computer involved. See [AAB conversion](#aab-conversion).
- **Opens from anywhere.** Tap an APK-family file in a file manager, a browser download or the share sheet, and it opens here.
- **Install history.** Every install is listed with its result, and you can clear the list whenever you want.
- **English and Arabic**, full RTL, light/dark/system theme, Material 3.
- **No account.** No login, no cloud, no analytics SDK. The app is free and shows a native ad on the Install and History tabs; ads come from Google AdMob with Google's UMP consent dialog.

## Supported formats

| Format | What it is | What the app does |
| --- | --- | --- |
| `.apk` | Single app package | Installs it directly |
| `.xapk` | APK plus split APKs, sometimes with OBB data | Installs the base and the splits that fit this phone; OBB data files are not copied |
| `.apks` | Split set exported by bundletool | Installs the base and the matching splits in one session |
| `.apkm` | APKMirror bundle | Installs the base and the matching splits in one session |
| `.aab` | App Bundle built for Play | Converts the base module to one signed APK on the phone |

## AAB conversion

An AAB is built for Play, not for phones, so the app converts it locally:

1. The bundle's protobuf manifest and resources are converted with a bundled static `aapt2` (from [Lzhiyong/android-sdk-tools](https://github.com/Lzhiyong/android-sdk-tools)).
2. The base module is repacked into a single APK, zipaligned, and signed with the app's built-in key using `apksig`.
3. The result is installed like any other APK.

Limits worth knowing:

- **Base module only.** Dynamic feature modules and asset packs are not included.
- **Its own key.** A converted AAB is signed with the App Installer key, so it cannot update an app that came from Play. Uninstall the Play copy first, or the install fails with a signature conflict.

## Install

- **Google Play:** [com.karim_eg.apkInstaller](https://play.google.com/store/apps/details?id=com.karim_eg.apkInstaller)
- **Test builds:** debug APKs are attached to the [releases](../../releases). They are signed with a test key and use the `.debug` package suffix, so they install next to the Play version.

## Build

You need JDK 17 and the Android SDK (compileSdk 37).

```bash
./gradlew :app:assembleDebug
```

Debug builds are signed with the test key at `ci/installer-test.jks` (alias and password `installer`), get the `.debug` package suffix, and always use Google's test ad ids.

A release build needs your own upload key, which is not in this repository:

```bash
KEYSTORE_PATH=/path/to/upload.jks STORE_PASSWORD=... KEY_PASSWORD=... ./gradlew :app:assembleRelease
```

The key alias is `upload` (see `app/build.gradle.kts`). Release builds are minified with R8. The manual workflow in `.github/workflows/build.yml` builds a debug APK and attaches it to a pre-release; a release build there would also need the three signing variables above.

## Project layout

```
app/     Android app: manifest, resources, installer, AAB conversion, ads
shared/  Compose Multiplatform UI, strings (English and Arabic), theme
ci/      Test signing key used for debug builds
gradle/  Version catalog and wrapper
```

## Tech

Kotlin, Jetpack Compose through Compose Multiplatform, Material 3, Android Gradle Plugin with a version catalog, `apksig` for signing, a bundled static `aapt2`, Google Mobile Ads with the UMP consent SDK.

## Ads

The AdMob app id and native ad unit ids live in `gradle.properties`. They are public identifiers that ship inside every APK, not secrets. Release builds use them; debug builds always use Google's test ids.

## Developer

Karim Abdallah, Android developer.

- GitHub: [@karim-eg](https://github.com/karim-eg)
- Google Play: [Karim's apps](https://play.google.com/store/apps/dev?id=6033125290854254520)
- Website: [karim-eg.github.io](https://karim-eg.github.io)
