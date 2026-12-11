# Windows setup

How to build and run Nothing Lab from source on Windows. To just use the app, download the APK from the [latest release](https://github.com/bijay085/NothingLab/releases/latest) instead.

## Requirements

- Windows 10 or 11
- Android Studio with the Android SDK installed, using Java 17 or newer as the Gradle JDK
- A Nothing phone and a USB cable (Glyph lights, Glyph Toys, Always-on and wallpapers can only be tested on a real Nothing phone)
- An internet connection the first time you build

## Nothing's Glyph Matrix SDK

The build downloads `glyph-matrix-sdk-2.0.aar` from Nothing's official [GlyphMatrix Developer Kit](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit), checks that it is the genuine file, and saves it in `app/libs/`. If the download fails, download the file yourself and put it there. Its license does not allow sharing the file, so it is never committed to this repository.

If you prefer to fetch it by hand, you can run `bootstrap.ps1` from the project folder:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\bootstrap.ps1
```

Read the script before you run it.

## Build and run

1. Download the project (**Code > Download ZIP**, or `git clone https://github.com/bijay085/NothingLab.git`).
2. In Android Studio choose **Open** and pick the project folder. Wait for Gradle to finish syncing.
3. On the phone, turn on **Developer options > USB debugging**, connect it, and accept the prompt on the phone.
4. Click **Run** in Android Studio to install the debug app.

From a terminal in the project folder instead:

```powershell
./gradlew.bat :app:assembleDebug
./gradlew.bat :app:testDebugUnitTest
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

An APK you build is signed with your own key, so uninstall it before installing an official release.

## Testing Glyph on the phone

- Open Nothing Lab, go to the **Glyph** screen and preview an animation.
- For Always-on, open **Settings > Glyph Interface > Flip to Glyph > Always-on Glyph Toy**, select **Nothing Lab**, then lock the phone and look at the back.

## Troubleshooting

- If the app runs but the Matrix stays dark, check that Glyph Interface is turned on in the phone's settings.
- An Always-on Glyph Toy has to be selected in the phone's settings; installing the app alone is not enough. Toggle Glyph Interface off and on if the phone doesn't refresh after you pick a new one.
- Phone (4a) Pro supports Always-on Glyph Toys only, not Glyph Button interaction.
- If Android Studio shows Glyph errors while testing, try enabling Nothing's debug mode (it expires after 48 hours): `adb shell settings put global nt_glyph_interface_debug_enable 1`
- Use Logcat to see what the app logs while you test.
