[![MIT License](https://img.shields.io/badge/license-MIT-rgb%2813%2C71%2C161%29)](https://github.com/opatry/h2go/blob/main/LICENSE)
[![Build & Test](https://github.com/opatry/h2go/actions/workflows/build.yml/badge.svg)](https://github.com/opatry/h2go/actions/workflows/build.yml)
![Coverage 97%](https://img.shields.io/badge/Coverage-97%25-rgb%2860%2C179%2C113%29)

---

<div align="center">
<img src="fastlane/metadata/store/en-US/images/featureGraphic.png" width="500">
</div>

# H₂Go! 💧

**Your minimalist companion for daily water tracking.**

Built with a modern Android stack, **H₂Go!** is designed to be simple, fast, and supportive. Stay hydrated without thinking about it, one tap at a time.

<div align="center">
<img src="fastlane/metadata/store/en-US/images/phoneScreenshots/1_today.png" width="19%" alt="Today: glasses logged, progress and the add button">
<img src="fastlane/metadata/store/en-US/images/phoneScreenshots/2_widget.png" width="19%" alt="Widget on the home screen">
<img src="fastlane/metadata/store/en-US/images/phoneScreenshots/3_history.png" width="19%" alt="History: month and week charts">
<img src="fastlane/metadata/store/en-US/images/phoneScreenshots/4_reminder.png" width="19%" alt="Reminder notification">
<img src="fastlane/metadata/store/en-US/images/phoneScreenshots/5_widget-sizes.png" width="19%" alt="Widget in several sizes, light and dark">
</div>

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

## 🔥 Firebase

The sync, the crash reports and the usage statistics need a Firebase project. See the [setup guide](firebase/README.md).

## 🤝 Contributing

Contributions are what make the open-source community such an amazing place to learn, inspire, and create. Any contributions you make are **greatly appreciated**. Please check out our [contribution guidelines](CONTRIBUTING.md) and the open [issues](https://github.com/opatry/h2go/issues).

## ⚖️  License

```
The MIT License (MIT)

Copyright (c) 2025 Olivier Patry

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```
