# H2Go — Android hydration tracker

Simple Android app to track daily water intake: one tap adds a glass, from the app or a home screen widget.
Coding rules are in @CODING_GUIDELINES.md. This file holds the durable project facts for Claude.

This repository is self-contained: it never assumes any other checkout exists on the machine.

## Modules

- `:h2go-app` — the application: UI, navigation, DI, persistence, widget.
- `:onboarding` — onboarding feature module.
- `:tracking` — daily records and glasses: persistence, use cases and the Today screen. Settings go through its `ApplyPreferencesUseCase`, which keeps the target of today in step.
- `:preferences` — stored preferences: domain and persistence, no screen.
- `:settings` — Settings and Credits screens.
- `:design-system` — `H2GoTheme`: brand colors, fonts, typography, motion, and the shared components (`H2GoScaffold`, `H2GoListGroup`, `H2GoBottomSheet`, `H2GoImmersive`…). Brand reference: `design/brand.html`.
- `:lucide-icons` — generated `ImageVector` extension properties for Lucide icons.
- `:diagnostics` — `AppLogger`: user events, screens and caught errors. Release sends them to Crashlytics, debug to Logcat.
- `:detekt-rules` — custom detekt rules.
- `:test-util`, `:android-test-util` — shared test utilities.

## Commands

```sh
./gradlew :h2go-app:assembleDebug                       # build
./gradlew test                                          # JVM unit tests
./gradlew koverXmlReportCoverage koverLogCoverage koverVerifyCoverage   # coverage report + floors
./gradlew detekt                                        # static analysis (detekt + ktlint)
node tools/lucide/generate-lucide-icons.mjs             # generate missing icons (downloads SVGs)
node tools/lucide/generate-lucide-icons.mjs --check     # list icons stale vs latest lucide-static
node tools/store/generate.mjs                           # render store graphics and icons, see tools/store/README.md
```

## Checking the UI

Take the first of these that can show what changed, and load the `apksim` skill before the second:

1. JVM tests, for logic and state.
2. apksim, the default for looking at the app: screens, navigation, tap and scroll flows, rotation. No emulator, one command to launch.
3. A device or an existing emulator, only for what apksim cannot show: the home screen widget and pinning it, notifications, system dialogs, splash, predictive back, animation timing, performance.

**Never create an emulator (AVD) or download a system image. Ask first.** The same goes for a physical device: ask before using one. A running emulator may belong to another session: ask before installing on one you did not start.

Say which one you used, and what was left unchecked.

## Android CLI

Use the `android` CLI (see the `android-cli` skill) whenever it fits, instead of raw `adb` or ad hoc scripts:

- Install and launch a debug build: build with `./gradlew :h2go-app:assembleDebug` (APK at `h2go-app/build/outputs/apk/debug/h2go-app-debug.apk`), then `android install --device=<serial> <apk>` and `android run --device=<serial> --apks=<apk>`. Several devices can be attached at once, so always pass `--device`.
- The emulator and inspection commands below are for step 3 of "Checking the UI".
- Emulators: `android emulator list`, then `android emulator start <name>`; it returns once the device is ready, as `emulator-5554`.
- Inspect a running app: `android layout --device=<serial>` dumps the UI tree as JSON; `android screen capture --device=<serial> -o <file>` saves a PNG. Look at the PNG before acting on it. `--annotate` numbers the elements, and `android screen resolve --screenshot <png> --string "#<n>"` gives the coordinates of element n.
- Docs: `android docs search "<keywords>"`, then `android docs fetch kb://...`. The first search downloads the knowledge base.
- Keep captures out of the repository.

## Facts that bite

- Dependency versions live in `gradle/libs.versions.toml`.
- Koin 4 is the DI container.
- There is no remote API: business logic lives in the app's own domain layer (use cases), not in a backend.
- In-app updates are offered on Today only, by the level chosen in the publish workflow: feature and bugfix are flexible, hotfix is immediate, none is not offered. Play counts the priority of every version between the installed one and the latest, on any track: a hotfix published on internal as a test also reaches the production users who skip it.
- The Play rating card is asked for on Today only (`review` package, rules in `IsReviewDueUseCase`). Play decides whether to show it and never tells, so the card is checked with a build installed from the internal track. No button may open it, nor any question come before it: Google forbids both, so the Settings row opens the store page.
- A new module with tests is added to `koverProjects` in the root `build.gradle.kts`, or its coverage is not checked.
- After changing a rule in `:detekt-rules`, run `./gradlew --stop` first: a running daemon keeps the old rules and reports nothing.
- Build and coverage checks run in CI (`.github/workflows/`); keep them green.
- Before every commit, run `./gradlew test detekt koverVerifyCoverage` and make sure it passes. It is the same gate as CI. Coverage floor: 95% for instructions, lines and branches (`build.gradle.kts`). Branch coverage has very little margin, so every new branch needs its test in the same change.

## Working with the agent (worktree flow)

Every task starts in a git worktree under `.claude/worktrees/` on its own branch, never by editing the main checkout. Work stays local: do not push.

1. Create the worktree on a task branch from `main`, and work only there. Name every git command with its target (`git -C <worktree> ...`) rather than `cd` chains.
2. Commit on the task branch; verify in the worktree before finishing. A finished task is a commit on its branch, and the agent reports that and stops.
3. Merging into local `main` is not part of finishing. Do it only when the user explicitly asks to merge or land the work. Then, from the main checkout: `git merge --no-ff <task>`, one merge commit per task.
4. Clean up only after a requested merge, in this order:
   - `git worktree remove <worktree-path>`. It refuses a dirty worktree, so unfinished work is never lost.
   - `git branch -d <task>`. Run it after the removal, since git refuses to delete a branch still checked out in a worktree. Lowercase `-d` refuses anything not merged into `main`.
   - If an empty directory remains under `.claude/worktrees/`, `rmdir` it. Never `rm -r`.
5. Check with `git worktree list` and `git branch --merged main` that no landed worktree or branch is left behind. Stashes are shared across worktrees: never use bare `git stash` or `git stash pop`.

### Branch ownership and ambiguity

- Only rebase, rename, reset or delete a branch or worktree that this session created. For anything else, list the candidates and ask which one the user means.
- When a request could apply to more than one branch, worktree, file or commit, ask before acting. Do not pick the most likely one.
- Check `git worktree list` and `git branch` at the start of a session, so you know which branches are yours.

## Attribution

- Do not add Claude co-author or attribution trailers to git commits.
- Do not add a "Generated with Claude Code" or similar footer to pull request bodies.
- Do not add a generated-by footer to GitHub issues, either.
