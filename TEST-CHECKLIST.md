# Focus Switch 0.1.2 testing checklist

## Automated unit tests

- [ ] Run `testDebugUnitTest` through the Windows build script. Confirm YouTube is covered even with a preexisting selection that omits it, selected apps still match, and other apps stay available.
- [ ] Run `lintDebug` and review findings with the SDK installed.

## Emulator smoke tests

Use an API 35 or newer emulator. Use the Galaxy for One UI behavior and YouTube validation even if the emulator includes YouTube.

- [ ] Open the app for the first time. Confirm Free Time and the Accessibility warning.
- [ ] Toggle from the app with tap, drag in both directions, and keyboard or TalkBack activation. Confirm that UI and state agree.
- [ ] Add a widget and tile. Toggle from each control and open the app to verify the same mode.
- [ ] Select a disposable test app. Open it in each mode, check that Return to work goes to the launcher, and switch off via Quick Settings while its overlay is visible.
- [ ] Set a multiline message, save it, preview it, then open your selected app. Repeat after restarting the process.
- [ ] Switch among Light, Dark, and Match system. Test larger text and landscape. Turn off Android animations and verify the switch respects the animator scale.

## Galaxy A17 and One UI

- [ ] Record Android version, One UI version, YouTube version, and selected launcher grid.
- [ ] Give Accessibility permission. Open X, Instagram, TikTok and another selected app in Work Mode, then repeat in Free Time. Open an unselected app and check it remains usable.
- [ ] While the overlay is visible, verify the Home gesture, notification shade, Quick Settings and system Settings remain reachable. Open the dialer and confirm it is accessible without placing an emergency call.
- [ ] Try fast app switches and opening a permission dialog. Watch for stale overlays or overlay loops. Test returning to the blocked app from Recents.
- [ ] Add the widget next to normal icons on two home grid configurations. Confirm the compact footprint, the white knob on the correct side, the current-mode label and warning mark. Try horizontal resizing if available.
- [ ] Add two widget instances. Tap each repeatedly and compare the state in both widgets, the app and Quick Settings.
- [ ] Close the app from Recents and toggle from the widget. Restart the phone, unlock it, and verify the saved mode, selected apps, message and Accessibility service status.
- [ ] Revoke Accessibility while in Work Mode, verify the overlay disappears and warnings appear, then restore it. Check disconnect and recovery with Samsung battery optimization enabled.
- [ ] Leave Work Mode and Free Time active for separate normal-use periods. Check Samsung’s battery usage display for unusual background drain.
- [ ] Install a same-key version with a higher version code over the first one. Confirm the mode, selected apps, message, and theme survive.

## YouTube verification on the Galaxy A17

- [ ] While in Work Mode, launch YouTube from the home screen, then try a video and a Shorts link that open the app. Confirm the standard blocker appears each time.
- [ ] Switch to Free Time and repeat. Confirm the app and its links open normally.
