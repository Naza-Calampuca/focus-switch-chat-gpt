# Focus Switch 0.1.2

Native Kotlin app for switching between Work Mode and Free Time on Android. Work Mode uses a local Accessibility service to show a motivational blocking screen over selected apps. Work Mode always blocks the entire YouTube Android app, including links that open it. Free Time removes restrictions. The app starts in Free Time.

## Get the APK

Open **Releases** for the latest installable Android build. GitHub Actions builds the APK, runs unit tests, and checks app launch and both modes on an Android 15 emulator before publishing. See [GITHUB-BUILD.md](GITHUB-BUILD.md) for details.

## Project files

- [WINDOWS-SETUP.md](WINDOWS-SETUP.md) covers building the APK, installing it on a Galaxy A17, enabling Accessibility, adding the widget and tile, and signing updates.
- [TEST-CHECKLIST.md](TEST-CHECKLIST.md) covers unit, emulator, and physical-device tests.
- [CHANGELOG.md](CHANGELOG.md) records the first release.

## Implementation

The main app, widget, tile, and Accessibility service run in the same process when live and use a shared preferences file. The Accessibility service requests foreground/window events during Work Mode. Free Time clears the overlay and turns off the service’s event mask. No foreground service, polling job, analytics, or network permission is included. The package picker shows launchable apps and omits protected system packages, launcher apps, the default dialer, Focus Switch, and YouTube.

The home screen widget requests a 1 × 1 cell with optional horizontal resizing. The launcher determines the actual grid footprint and padding. A tap changes the mode and replaces the artwork in every widget instance. The app’s switch supports tapping, horizontal dragging, press compression, a spring settle, and optional haptics. It uses Android’s animator duration setting. The widget uses Android RemoteViews, so dragging, press compression, spring animation, and haptic feedback are available only inside the app. The widget uses a lock for Work Mode and a moon for Free Time, with no caption under the switch. An exclamation mark inside the switch and an Accessibility subtitle on the tile indicate when the service is unavailable.

## Known limitations

- Links that stay in a web browser follow the browser’s blocking setting. Return to work opens the launcher. Android manages the blocked app’s entry in Recents.
- Picture-in-picture, Samsung pop-up and split-screen windows, external displays, Secure Folder and cloned apps are outside the verified scope.
- Restrictions resume after Android reconnects the service. A device restart may require unlocking before the app’s settings are available. Force Stop can prevent the service from running until you launch the app again.
- Galaxy A17 and One UI behavior require physical-device testing.

## Platform references

[Android widget sizing](https://developer.android.com/develop/ui/views/appwidgets/layouts) · [AGP 8.7 toolchain](https://developer.android.com/build/releases/agp-8-7-0-release-notes) · [Android restricted settings](https://support.google.com/android/answer/12623953) · [Samsung background usage limits](https://www.samsung.com/us/support/answer/ANS10003442/)
