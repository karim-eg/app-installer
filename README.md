<p align="center">
  <img src="docs/icon.png" width="112" alt="App Installer icon">
</p>

<h1 align="center">Universal App Installer</h1>

<p align="center">
  Android app for inspecting and installing APK, XAPK, APKS, APKM and AAB files.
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

Current screenshots:

| Install | File details | Batch install |
|:--:|:--:|:--:|
| <img src="docs/screenshots/current-en-install.jpg" width="180" alt="Install screen"> | <img src="docs/screenshots/current-en-file-details.jpg" width="180" alt="File details"> | <img src="docs/screenshots/current-en-batch-install.jpg" width="180" alt="Batch install"> |
| History | Settings | |
| <img src="docs/screenshots/current-en-history.jpg" width="180" alt="Install history"> | <img src="docs/screenshots/current-en-settings.jpg" width="180" alt="Settings"> | |

## What it does

Choose package files from the device, or open a supported file from a file manager, browser or another app. Before installation, the details screen shows the package name, version, size and requested permissions. It compares the file's version with the installed version for the same package
and flags an older version. For package files with a signing certificate, the signature row compares the file's certificate with the installed app's certificate for that package; certificate details include SHA-256 fingerprints. Converted AABs use the app's built-in signing key.

The permissions section lists the package's requested permissions and marks Android's dangerous permissions. Multiple selected files can be installed one at a time in the selected order, with a result shown for each file. Completed installation results appear in the History tab.

From another app's share sheet, choose **Save to files** to open Android's file picker and choose where to save the shared package.

## Supported formats

| Format | Handling |
| --- | --- |
| `.apk` | Inspects and installs a single APK. |
| `.xapk` | Installs the base APK and device-matching splits. OBB data files are not copied. |
| `.apks` | Installs the base APK and matching splits in one session. |
| `.apkm` | Installs the base APK and matching splits in one session. |
| `.aab` | Converts the base module to one APK on the device, then installs it. |

AAB conversion does not include dynamic feature modules or asset packs. The converted APK is signed with the app's built-in key, so it cannot update a copy signed with a different key, such as the Play-installed app. Uninstall that copy before installing the converted APK.

## Build

Install JDK 17 and Android SDK platform 37, then build the debug APK with:

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`. The GitHub Actions workflow runs only when manually started. It builds the debug APK and uploads it as a workflow artifact; it does not publish a release.

## Project layout

```text
app/     Android app, package inspection and installation, AAB conversion
shared/  Compose UI, English and Arabic strings, theme
```

## Developer

Karim Abdallah

- GitHub: [@karim-eg](https://github.com/karim-eg)
- Google Play: [Karim's apps](https://play.google.com/store/apps/dev?id=6033125290854254520)
- Website: [karim-eg.github.io](https://karim-eg.github.io)
