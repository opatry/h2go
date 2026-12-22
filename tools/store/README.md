# Store assets tooling

Generates the Google Play graphics and screenshots, plus the website and IDE icons, from HTML and SVG masters.

```sh
ANDROID_SERIAL=emulator-5554 tools/store/capture.sh   # capture the app screens and the widget in English and French
node tools/store/generate.mjs                         # render every asset
_ci/check_playstore_requirements.sh                   # check text lengths
```

The capture is only needed when the app screens or the widget change. Without it, everything but the screenshots is generated.
Review `tools/store/build/overview.html` before publishing: it shows both listings as they would be uploaded.

| To change | Edit |
|---|---|
| Icon | `design/icon/icon.svg` (the launcher vectors in `h2go-app/src/main/res/drawable` are separate) |
| Feature graphic | `design/icon/feature-graphic.html` |
| Screenshot captions and order | `captions.json` |
| Screenshot layout | `templates/phone.html`, or `templates/<screen>.html` for a screen with a layout of its own |
| Home screen around the widget | `templates/widget.html` |
| Sizes, themes and counts of the widgets | `StoreWidgetCaptureTest` in `h2go-app/src/androidTest` |
| Screens to capture | the loop at the end of `capture.sh`, then `captions.json` |
| Store texts | `fastlane/metadata/store/<locale>/*.txt` |

`capture.sh` accepts parts to run only some of the work: `screens`, `widgets`.
`generate.mjs` accepts steps to run only part of the work: `icons`, `graphic`, `screenshots`, `overview`.

## Good to know

- `capture.sh` installs the debug build and **clears its data** on the device, so the serial is always explicit. Use an Android 13+ emulator with a 1080 x 2400 screen and wifi on.
- The home screen is drawn in HTML, but the widget on it is the real one, rendered by an instrumented test. `capture.sh widgets` keeps the data of the app and works on any emulator, whatever its launcher and screen size. Run it after any change to the widget.
- `APK=<path>` captures the screens of an existing build instead of building one.
- Play refuses phone screenshots longer than 2:1, so captures are placed on a 1080 x 1920 canvas.
- Play shows HTML tags literally in descriptions: keep them in plain text.
- Screenshots and descriptions must only show what the app does today.
- `build/` is gitignored.

Requirements: Node, Google Chrome (override with `CHROME=`), ImageMagick, and `adb` and Python 3 for captures.
