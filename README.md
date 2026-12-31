# Gamepass

Android APK inspector (debug build).

## Current capabilities
- Select an APK using Android's document picker.
- Read package name, version, SDK levels, declared permissions and component counts.
- Calculate the APK SHA-256 digest and display available signing-certificate fingerprints.
- Build a debug APK automatically with GitHub Actions.

## Important scope
This is a real static metadata inspection tool. It does not patch third-party billing, forge purchase receipts, or unlock paid features. Payment-flow testing requires an app integration or an authorized test build.

## Build
Run `gradle assembleDebug` with JDK 17 and Android SDK 35.
