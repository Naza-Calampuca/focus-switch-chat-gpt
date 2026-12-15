# Build and install on Windows

## 1. Install the toolchain

1. Install [Android Studio](https://developer.android.com/studio) and [Eclipse Temurin JDK 17](https://adoptium.net/temurin/releases/?version=17). Keep track of the JDK installation folder. The project uses a Java 17 toolchain.
2. In Android Studio, open **More Actions → SDK Manager** from the welcome screen, or **Tools → SDK Manager** from a project. Under **SDK Platforms**, install **Android 15.0 (API 35)**. Under **SDK Tools**, install **Android SDK Platform-Tools** and **Android SDK Build-Tools 34.0.0**. Use **Show Package Details** to select that Build-Tools version. The default SDK folder is usually `%LOCALAPPDATA%\Android\Sdk`.
3. Extract the source ZIP. Open PowerShell in the extracted `Focus-Switch` folder, where `settings.gradle.kts` is located.

## 2. Build a test APK

Run the following command. Replace the JDK directory with the actual folder installed in step 1.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\build-windows.ps1 -JdkPath "C:\Program Files\Eclipse Adoptium\jdk-17.x.x-hotspot"
```

The script uses Gradle 8.9 and verifies its ZIP against Gradle’s [published SHA-256](https://gradle.org/release-checksums/). The first build needs internet access for the Gradle distribution, plugins, and test dependencies. The default tasks build the debug APK and run the included tests. Add `-SdkPath "D:\Android\Sdk"` if your SDK lives outside the default location. The output APK is `app\build\outputs\apk\debug\app-debug.apk`. Unit test results are in `app\build\reports\tests\testDebugUnitTest\index.html`.

To build in Android Studio, install [Gradle 8.9](https://gradle.org/releases/) or use the distribution the script extracted under `%LOCALAPPDATA%\FocusSwitch\build-tools\gradle-8.9`. Open the project in Android Studio. In **Settings → Build, Execution, Deployment → Build Tools → Gradle**, select the local Gradle distribution and set Gradle JDK to JDK 17. Sync and use **Build → Generate Bundle(s) / APK(s) → Generate APK(s)** with the debug variant. Menu labels can vary by Android Studio release.

## 3. Install and enable protection on the Galaxy A17

1. Copy the APK to your phone, open it in **My Files**, and follow the Android prompts. If prompted, allow the specific source app to install the APK. Alternatively, with Android Platform-Tools installed and USB debugging enabled, connect the phone, approve the debugging prompt, and run `adb install -r app\build\outputs\apk\debug\app-debug.apk`.
2. Open **Focus Switch → Accessibility setup → Open Accessibility**. On One UI, look under **Accessibility → Installed apps → Focus Switch**. Enable the service, then return to Focus Switch.
3. If Android says the accessibility setting is restricted, go to **Settings → Apps → Focus Switch → ⋮ → Allow restricted settings**, then try the Accessibility setup again. If that option is missing or a device policy prevents the change, keep Focus Switch in Free Time and check the phone’s installer and device-management settings.
4. Turn on Work Mode and test one selected app. Swipe down to Quick Settings and confirm the system controls remain reachable while the blocking screen is open.
5. If the service repeatedly disconnects on your phone, check **Settings → Battery → Background usage limits**. Remove Focus Switch from Sleeping or Deep sleeping apps if listed. If needed, add it to **Never auto sleeping apps**. Confirm the service is enabled again after testing.

## 4. Add the controls

- **Widget**. Touch and hold a blank spot on the home screen, choose **Widgets**, find **Focus Switch**, and tap **Add** or drag it onto the grid. Resize horizontally if One UI offers it. Tap the pill to change modes. The ! next to the label means Accessibility is unavailable.
- **Quick Settings**. Swipe down twice, open the **Edit** menu, and drag **Focus Switch** into the active buttons. On One UI versions with separate notification and Quick Settings panels, open Quick Settings first. The tile shows whether Accessibility is unavailable.

## 5. Sign the version you want to keep

If you want settings to carry forward from the first installation, generate a signed release APK before installing that first permanent copy.

1. In Android Studio choose **Build → Generate Signed Bundle / APK → APK** and select the **app** module.
2. Create a personal keystore outside the source tree. Store a private backup of the file, alias, and passwords. Select **release** and finish the wizard.
3. Install the signed release APK the same way you would install the test APK.
4. For future versions, keep the application ID `app.focusswitch.android` and sign with the same key. Increase `versionCode` in `app/build.gradle.kts`, then install the new APK over the existing copy. Use `adb install -r` if installing from the command line.
5. Debug and release APKs normally use different keys. Switching from a debug trial to a release signed with a different key requires removing the trial, which deletes its local preferences. If you choose to keep using debug builds, back up the original debug keystore so later builds can use the same key.

[Android Studio APK builds](https://developer.android.com/build/build-for-release) · [Android app signing](https://developer.android.com/studio/publish/app-signing)
