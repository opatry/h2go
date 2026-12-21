---
name: android-platform
description: Use when a change touches intents, sharing, browser links, notifications, clipboard, the home screen widget, system bars or window size in H2Go.
---

# Android platform

Checklist for platform integration. Platform APIs go through one wrapper; screens never call Android APIs directly.

- **Browser links:** open in a Custom Tab.
- **Sharing:** `ShareCompat` with a title, built in one helper.
- **Files:** FileProvider, `ClipData`, and a read grant on the intent.
- **Notifications:** the channel is created at startup; PendingIntents are immutable with an explicit component.
- **Widget:** the widget is a separate entry point; its tap action must update the same stored state the app reads, then refresh the widget.
- **Feedback:** Snackbar, not Toast.
- **Clipboard:** `rememberCopyToClipboard()` in `PlatformActions.kt`, the only user of `LocalClipboard`. Screens get a callback.
- **Window size:** size from the window, not the configuration. Check landscape on a phone: about 360 dp high, with a cutout on the side.
- **System bars:** `MainNavigation` is the only owner of the status bar icon color. Screens never set it.
- **Immersive screen** (dark background in both themes, such as Welcome): wrap its content in `H2GoImmersive`, which provides the dark colors and the content color, and add its route to `immersiveRoutes` in `MainNavigation`, which makes the status bar icons light.
