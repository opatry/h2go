# Store assets tooling

Generates the Google Play graphics and screenshots, plus the website and IDE icons, from HTML and SVG masters.

```sh
ANDROID_SERIAL=emulator-5554 tools/store/capture.sh   # capture the app screens in English and French
node tools/store/generate.mjs                         # render every asset
_ci/check_playstore_requirements.sh                   # check text lengths
```

The capture is only needed when the app screens change. Without it, everything but the screenshots is generated.
Review `tools/store/build/overview.html` before publishing: it shows both listings as they would be uploaded.

| To change | Edit |
|---|---|
| Icon | `design/icon/icon.svg` (the launcher vectors in `h2go-app/src/main/res/drawable` are separate) |
| Feature graphic | `design/icon/feature-graphic.html` |
| Screenshot captions and order | `captions.json` |
| Screenshot layout | `templates/phone.html` |
| Screens to capture | the loop at the end of `capture.sh`, then `captions.json` |
| Store texts | `fastlane/metadata/store/<locale>/*.txt` |

`generate.mjs` accepts steps to run only part of the work: `icons`, `graphic`, `screenshots`, `overview`.

## Good to know

- `capture.sh` installs the debug build and **clears its data** on the device, so the serial is always explicit. Use an Android 13+ emulator with a 1080 x 2400 screen and wifi on.
- `APK=<path>` captures an existing build instead of building one.
- Play refuses phone screenshots longer than 2:1, so captures are placed on a 1080 x 1920 canvas.
- Play shows HTML tags literally in descriptions: keep them in plain text.
- Screenshots and descriptions must only show what the app does today.
- `build/` is gitignored.

Requirements: Node, Google Chrome (override with `CHROME=`), ImageMagick, and `adb` and Python 3 for captures.
