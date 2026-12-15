# Focus Switch 0.1.0 testing checklist

Status at delivery. The source archive and its XML structure were checked in the workspace. Android compilation, unit tests, emulator tests, and Galaxy A17 tests are pending.

## Automated unit tests

- [ ] Run `testDebugUnitTest` through the Windows build script. Confirm the tests cover priority between YouTube search, results, Home, normal videos, and Shorts, the English and Spanish navigation labels, and the unknown-screen fallback.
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

Repeat in English and Spanish. Record the exact screen and the action that preceded unexpected behavior.

- [ ] Launch YouTube Home in Work Mode. Check that the recognized Home screen shows a gate and Search YouTube opens the native search UI.
- [ ] Type a tutorial query. Check suggestions, search results, and opening a normal video.
- [ ] Use playback controls, expand the description, enter and exit full screen, rotate the phone, and return to search results.
- [ ] Open a normal video through a direct link from another app. Confirm playback remains accessible.
- [ ] Attempt to open Shorts from the bottom tab and from a direct Shorts link. Record any route that stays open.
- [ ] Enable Explore and Trending filtering. Test any available entry points and record unsupported routes.
- [ ] With a gate showing, turn off Work Mode from Quick Settings. Confirm normal feeds and Shorts become usable immediately.
- [ ] Confirm that video recommendations, Shorts shelves, and end screens behave normally in this release.

