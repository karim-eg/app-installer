<p align="center">
  <img src="docs/icon.png" width="112" alt="App Installer icon">
</p>

<h1 align="center">Universal App Installer</h1>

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
  <img src="https://kotlin.link/awesome-kotlin.svg">
  <img src="https://app.codacy.com/project/badge/Grade/8a428ccbcbf141349d17751aff8b0ba7">
</p>

Don't forget to <a href="https://github.com/karim-eg/app-installer">Star</a> the project

## Screenshots

| Pick a file | AAB converted on the phone | Package details before install | Settings |
|:--:|:--:|:--:|:--:|
| <img src="docs/screenshots/01-install.png" width="200" alt="Install tab"> | <img src="docs/screenshots/02-aab-converted.png" width="200" alt="AAB converted to an APK"> | <img src="docs/screenshots/03-apk-details.png" width="200" alt="Package details"> | <img src="docs/screenshots/04-settings.png" width="200" alt="Settings"> |

## What it does

- **Reads the file first.** Before anything installs you see the app name, package name, version, size and how many permissions it asks for.
- **Split packages work.** XAPK, APKS and APKM files install as one session, and the app picks the split APKs that match this phone's CPU, screen density and language.
- **AAB on the phone.** An `.aab` bundle is turned into one signed APK on the device, with no computer involved. See [AAB conversion](#aab-conversion).
- **Opens from anywhere.** Tap an APK-family file in a file manager, a browser download or the share sheet, and it opens here.
- **Pulled out of the phone.** The Apps tab lists what is installed and saves any app's package, split files included, as one `.xapk` you can keep or send.
- **Checked before it runs.** The picked file's signing certificate and SHA-256 are shown next to the installed app's, with a warning when the two keys differ, and the version is compared so an older file is flagged before you try.
- **Batch install.** Pick several files, see each one, and they install in order with a result per file.
- **Permissions in plain words.** The permissions a package asks for are listed, with the sensitive ones marked.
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

## Package tools

- **Extract.** The APK files of an installed app are readable without root, so the Apps tab copies them out: a single APK as it is, an app with split files as one `.xapk` (base plus splits plus `manifest.json`) that this app reads back.
- **Visibility limit.** Android 11 and later only show an app the packages it is allowed to query. This app declares the launcher query, so the list holds every app with a launcher icon. System packages without one stay hidden; that is a platform rule, not a missing permission.
- **Signatures.** A file's certificate is read with `apksig`; the installed app's certificate comes from `PackageManager`. Both SHA-256 fingerprints are shown, and a mismatch is called out because Android refuses such an update.
- **Versions.** The file's `versionCode` is compared with the installed one, and a downgrade is explained before the install, since Android blocks it until the newer copy is removed.
- **Batch.** Files are read first, then installed one session after another; each row keeps its own result.

## Install

- **Google Play:** [com.karim_eg.apkInstaller](https://play.google.com/store/apps/details?id=com.karim_eg.apkInstaller)

## Build

You need JDK 17 and the Android SDK (compileSdk 37). A release build needs your own upload key, which is not in this repository:

```bash
KEYSTORE_PATH=/path/to/upload.jks STORE_PASSWORD=... KEY_PASSWORD=... ./gradlew :app:assembleRelease
```

The key alias is `upload` (see `app/build.gradle.kts`). Release builds are minified with R8.

## Project layout

```
app/     Android app: manifest, resources, installer, AAB conversion, ads
shared/  Compose Multiplatform UI, strings (English and Arabic), theme
gradle/  Version catalog and wrapper
```

## Tech

Kotlin, Jetpack Compose through Compose Multiplatform, Material 3, Android Gradle Plugin with a version catalog, `apksig` for signing, a bundled static `aapt2`, Google Mobile Ads with the UMP consent SDK.

## Developer

Karim Abdallah, Android developer.

- GitHub: [@karim-eg](https://github.com/karim-eg)
- Google Play: [Karim's apps](https://play.google.com/store/apps/dev?id=6033125290854254520)
- Website: [karim-eg.github.io](https://karim-eg.github.io)
