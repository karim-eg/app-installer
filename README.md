# App Installer

Android app that installs `.apk`, `.xapk`, `.apks` and `.apkm` files (split packages included). `.aab` files are recognised but cannot be installed directly (see below).

- Modern Material 3 UI, light/dark, English and Arabic (RTL)
- AdMob native ad (Google test ids by default, see `gradle.properties`)
- Kotlin Multiplatform setup: `:shared` (UI) and `:app` (Android), version catalog in `gradle/libs.versions.toml`
- Debug builds get the `.debug` package suffix and `[d]` before the app name

## AdMob
`admobAppId` and `admobNativeId` in `gradle.properties` are Google's public test ids. Replace them with real ids before publishing. Debug builds always use test ids.

## AAB
An AAB is a publishing bundle. Installing one needs bundletool and aapt2 to turn it into APKs, which does not run inside an Android app. Use APK, XAPK, APKS or APKM.

## Build
`./gradlew :app:assembleDebug` or run the "Build Android APK" workflow by hand.
