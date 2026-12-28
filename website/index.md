---
layout: home
title: H₂Go!
---

Built with a modern Android stack, **H₂Go!** is designed to be simple, fast, and supportive. Stay hydrated without thinking about it, one tap at a time.

[![H₂Go! on Play Store](assets/GetItOnGooglePlay_Badge_Web_color_English.png)](https://play.google.com/store/apps/details?id=net.opatry.h2go)

## ✨ Key Features

- **1-Tap Logging:** Add water instantly from the app or home screen widget.
- **Live-Updating Widget:** Your progress, always visible on your home screen.
- **Historical Insights:** Visualize your consistency with daily, weekly, and monthly charts.
- **Full Personalization:** Customize your daily goals, glass size, and units (ml/oz).
- **Smart Reminders:** Get gentle nudges when it's time to drink.
- **Optional Cloud Sync:** Restore your progress on a new phone, with your Google account.

## 🛠️  Tech stack

- [Kotlin](https://kotlinlang.org/)
- [Kotlin coroutines](https://kotlinlang.org/docs/reference/coroutines/coroutines-guide.html)
- [Room](https://developer.android.com/training/data-storage/room) for local persistence
- [Koin](https://insert-koin.io/) for dependency injection
- [Firebase](https://firebase.google.com/) for optional cloud sync (Authentication, Cloud Firestore), crash reports (Crashlytics) and usage statistics (Google Analytics for Firebase)
- [Material Design 3 Components](https://developer.android.com/develop/ui/compose/designsystems/material3)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [GitHub Actions](https://docs.github.com/en/actions) for CI
  - build the Android app
  - run tests
  - compute code coverage & check threshold
  - publish app on Play Store
  - publish companion website on [Github pages](https://pages.github.com/)

## 🔗 Links

- <span class="svg-icon">{% include lucide-icon-github.svg %}</span> [opatry/h2go](https://github.com/opatry/h2go)
- <span class="svg-icon">{% include lucide-icon-twitter.svg %}</span> [o_patry](https://twitter.com/opatry)
- <span class="svg-icon">{% include lucide-icon-shield-check.svg %}</span> [Privacy Policy]({% link legal/privacy-policy.md %})
- <span class="svg-icon">{% include lucide-icon-database-x.svg %}</span> [Delete your synced data]({% link delete-account/index.md %})
