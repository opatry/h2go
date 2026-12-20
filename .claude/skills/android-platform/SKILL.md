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
- **Clipboard:** `LocalClipboard`.
- **Window size:** size from the window, not the configuration.
- **System bars:** one owner for the icon color.
