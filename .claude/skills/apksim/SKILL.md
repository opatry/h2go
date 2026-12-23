---
name: apksim
description: Reference for running the H2Go debug APK in apksim, a native emulator-free Android runtime installed with the android CLI. Covers what it can and cannot do, launch flags, driving a running instance (screenshot, tap, key, view dump, logcat), exposing it to adb, and running several instances in parallel without collisions. Use first whenever the app has to be looked at or driven, before any emulator or device.
---

# apksim

apksim runs an APK natively on Linux x86_64 or macOS arm64 as one process with one window (API 37). No emulator, no system UI.

Invoke through the `android` CLI as `android apksim`. Examples set `ANDROID_CLI_APKSIM=1`; keep it.

## When to use it

The default for looking at the app (see "Checking the UI" in `CLAUDE.md`): onboarding, the Today screen, settings, and multi-step tap flows.

Not for: the home screen widget, notifications, intents, the IME, and real-device performance. Its launcher cannot pin widgets, so what offers the widget (the Settings row and the sheet on Today) is hidden there. Use a device or an existing emulator for those, as "Checking the UI" in `CLAUDE.md` says.

## Capabilities

Verified on H2Go with the debug build (`net.opatry.h2go.debug`):
- Launches the app to its first screen in about 0.2 s after the launch (`activityIdle ... 230 ms`); a fresh run (`--fresh`) starts at onboarding.
- Screenshots (`screenshot`), view-tree dump (`ctl dump-views`, JSON), and input state (`input state`).
- Taps (`input tap X Y`) reach the app: the onboarding "Continue" button at (540, 2260) moved to the preferences screen. A tap reports `handled=3/3` when consumed.
- A vertical `input swipe` scrolls Settings; the top bar settings icon opens it.
- `ctl quit` ends the run cleanly (exit 0); `--timeout` ends it with exit 124.
- `adbd --instance NAME --headless --no-register --port N` starts and listens; `--no-register` keeps it off the shared adb server.

Not measured: more than one concurrent instance on H2Go, RAM/CPU per instance, `key`, `text`, `logcat`, and `adbd` attached to `adb`.

## Build

```bash
./gradlew :h2go-app:assembleDebug
```

Expected output: `h2go-app/build/outputs/apk/debug/h2go-app-debug.apk`, package `net.opatry.h2go.debug` (the debug build type adds the `.debug` suffix). Confirm the file name after the build; there are no product flavors.

## Launch

```bash
ANDROID_CLI_APKSIM=1 android apksim -- h2go-app/build/outputs/apk/debug/h2go-app-debug.apk --headless --instance <name> --timeout 60
```

Flags:
- `--headless`: no window.
- `--instance NAME`: data sandbox at `~/.apksim/run/NAME`. Default is the package name.
- `--timeout SEC`: stop after SEC seconds; exit code 124.
- `--fresh`: wipe the app's data first. Use it to start from onboarding.
- `--activity NAME`: start a specific activity instead of the launcher one.
- `-- --es KEY VALUE` / `--ei KEY N` / `--ez KEY true|false`: extras on the launch intent.
- `--system-bars`: show fake status and navigation bars.

Exit codes: 0 finished or closed, 1 crashed, 2 could not start, 3 ANR, 124 timeout.

The run is foreground while the app runs. Background it to keep the shell free.

## Drive a running instance

Every command takes the instance name. Without one, it picks "the only running one", which is ambiguous when several run.

```bash
ANDROID_CLI_APKSIM=1 android apksim -- screenshot <name> /absolute/path/out.png
ANDROID_CLI_APKSIM=1 android apksim -- ctl <name> dump-views
ANDROID_CLI_APKSIM=1 android apksim -- input <name> tap X Y
ANDROID_CLI_APKSIM=1 android apksim -- input <name> swipe X1 Y1 X2 Y2 [MS]
ANDROID_CLI_APKSIM=1 android apksim -- input <name> key BACK
ANDROID_CLI_APKSIM=1 android apksim -- input <name> text "hello"
ANDROID_CLI_APKSIM=1 android apksim -- input <name> state
ANDROID_CLI_APKSIM=1 android apksim -- logcat <name>
```

- Coordinates are display pixels of the screenshot, not dp. Read the size from the first screenshot.
- Screenshots are large; write them to the scratchpad, not the repository.
- `help <command>` lists the rest: `install`, `uninstall`, `list`, `reset`, `instances`, `ctl ... quit`, `input ... scroll|pinch`, `rotate`, `am`, `dumpsys`.

## adb (`adbd`)

```bash
ANDROID_CLI_APKSIM=1 android apksim -- adbd --instance <name> --headless
```

- Runs in the foreground until Ctrl-C. Stops the apps it started when it stops.
- Registers under serial `emulator-5554` by default, which is the shared emulator's serial. `--no-register` keeps it off adb. `--port N` sets a unique port.
- `logcat` through adb was not confirmed to show app logs; `android apksim -- logcat <name>` was.

## Parallel instances

- The default instance name is the package name, identical for every build of this app. Two runs on different builds without `--instance` share one data sandbox, and the second install replaces the first's APK. Give each run its own `--instance`, and pass the same name to every later command.
- Use `--headless --timeout` for each run.
- `--debug` uses JDWP port 8700 by default; `--jdwp-port N` gives each run its own.
- Stop only processes you started. Find them by instance name or their exact command line; other sessions' runs can be active alongside yours.
- Each run builds nothing by itself, but each agent's Gradle build contends for CPU, memory and the Gradle daemon. Limits on concurrent builds are not measured here.

## Known noise

The launch log shows `AconfigStorageReadException` and `android.xr` warnings from the framework. The app ran normally despite them. Exit code 2 is the signal that the app did not start.
