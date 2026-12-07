# Personal Glyph Lab — Phase 1 (Phone 4a Pro)

This is a minimal Android Studio source project. It is not an APK.
The Nothing SDK AAR and Gradle wrapper files are intentionally NOT redistributed.
Run the bootstrap script to download them directly from Nothing's official repositories.

## Requirements
- Windows 10/11
- Android Studio with Android SDK Platform 35 and SDK Build Tools installed
- Embedded JDK 17 or later, selected as the Gradle JDK
- Nothing Phone (4a) Pro and a working USB cable
- Internet access the first time Gradle syncs and the SDK/wrapper are fetched

## Setup
1. Extract the project zip to a folder, e.g. `C:\Projects\PersonalGlyphLab`.
2. Open Windows PowerShell inside that folder.
3. Run `powershell -NoProfile -ExecutionPolicy Bypass -File .\bootstrap.ps1`
   (Review the script before running it; it downloads three official files.)
4. Launch Android Studio and choose **Open** > the project folder.
5. Let Gradle sync; approve SDK Platform 35 installation if requested.
6. Enable **Developer options > USB debugging** on the phone.
7. Connect by USB, accept the phone's RSA prompt, select your device.
8. Click Android Studio **Run** to install the debug APK.
9. Open **Personal Glyph Lab** and tap **Display live test pattern**.
10. For the AOD test, open **Settings > Glyph Interface > Flip to Glyph >
    Always-on Glyph Toy**, select **Glyph Lab Test Pattern**, enable the relevant
    Glyph features, lock or flip the phone face-down, and check the rear panel.

## Optional ADB steps
Android Studio Terminal:
    .\gradlew.bat testDebugUnitTest assembleDebug
    adb install -r app\build\outputs\apk\debug\app-debug.apk
If required while debugging (automatically expires after 48 hours):
    adb shell settings put global nt_glyph_interface_debug_enable 1

## Troubleshooting
- If the app runs but the Matrix remains dark, verify Glyph Interface is enabled.
- An AOD toy must be selected in system settings; installing the app alone is not enough.
- Phone (4a) Pro only supports AOD Glyph Toys, not Glyph Button interaction.
- Try toggling Glyph Interface off/on after selecting a new AOD toy if the OS doesn't refresh.
- Review Android Studio Logcat with tags PersonalGlyphLab and PersonalGlyphToy.
- Nothing's debug mode can expire; don't rely on it for a permanent final release.
- Android 16 removes Nothing's older API-key restriction; test metadata is retained
  based on Nothing's developer recommendation.
- If your installed system version does not support setAppMatrixFrame(), use the AOD path.
- The Settings shortcut uses an internal Nothing activity and may fall back to Settings.

## Sources
Official SDK: https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit
Official example: https://github.com/Nothing-Developer-Programme/GlyphMatrix-Example-Project
Official general SDK docs: https://github.com/Nothing-Developer-Programme/Glyph-Developer-Kit

## Scope
Single fixed test image; no editor, animation scheduler, networking, accounts,
foreground services, or background polling. No Play Store publishing.

## Verification
Source sanity checks were done prior to packaging.
Gradle build and device test must be completed on a Windows machine with
Android Studio and the official SDK. No compiled APK is included.
