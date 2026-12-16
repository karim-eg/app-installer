# App Installer

Android app that installs `.apk`, `.xapk`, `.apks` and `.apkm` files (split packages included).
`.aab` files are converted on the phone to one signed APK (base module only, see below).

- Modern Material 3 UI, light/dark, English and Arabic (RTL)
- AdMob native ad (Google test ids by default, see `gradle.properties`)
- Kotlin Multiplatform setup: `:shared` (UI) and `:app` (Android), version catalog in
  `gradle/libs.versions.toml`
- Debug builds get the `.debug` package suffix and `[d]` before the app name

## AdMob

`admobAppId` and `admobNativeId` in `gradle.properties` are Google's public test ids. Replace them
with real ids before publishing. Debug builds always use test ids.

## AAB

An AAB is converted on the phone: its protobuf manifest and resources are converted with a bundled
static `aapt2` (from Lzhiyong/android-sdk-tools), the base module is repacked into one APK, aligned
and signed with a built-in key (apksig), then installed like any APK.
Limits: only the base module (no dynamic feature modules or asset packs), signed with the App
Installer key, so it cannot update a copy installed from Play.

## Build

`./gradlew :app:assembleDebug` or run the "Build Android APK" workflow by hand.
