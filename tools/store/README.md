# Store assets tooling

Generates the Google Play graphics and screenshots, plus the website and IDE icons, from HTML and SVG masters.

```sh
ANDROID_SERIAL=emulator-5554 tools/store/capture.sh   # render the app screens and the widget in English and French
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
| Layout of one screenshot | `templates/<screen>.html` |
| Background and caption of all screenshots | `templates/page.html` |
| Sizes, themes and counts of the widgets | `StoreWidgetCaptureTest` in `h2go-app/src/androidTest` |
| Content of the app screens, and the parts saved on their own | `StoreScreenCaptureTest` in `tracking/src/androidTest` |
| Store texts | `fastlane/metadata/store/<locale>/*.txt` |

`capture.sh` accepts parts to run only some of the work: `screens`, `widgets`.
`generate.mjs` accepts steps to run only part of the work: `icons`, `graphic`, `screenshots`, `overview`.

## Good to know

- Nothing is captured from the screen of the device: instrumented tests render the real screens and the real widget with chosen content, in each language. Any device or emulator works, whatever its size, language and launcher, and only the smoothing of edges may vary slightly from one to another. `capture.sh` installs the debug app for the widget, and keeps its data.
- Run `capture.sh` after a change to Today, History or the widget, then look at the result.
- What Android draws is drawn in the templates: phone, status bar, home screen, lock screen and notification. The notification takes its texts from the app: `@string/<name>` in a template is a string of `h2go-app`.
- To add a screenshot: a caption in `captions.json`, a `templates/<screen>.html` and, for a new part of the app, a test tag saved by the capture test.
- Play refuses phone screenshots longer than 2:1, so every screenshot is 1080 x 1920.
- Play shows HTML tags literally in descriptions: keep them in plain text.
- Screenshots and descriptions must only show what the app does today.
- `build/` is gitignored.

Requirements: Node, Google Chrome (override with `CHROME=`), ImageMagick, and `adb` for captures.
