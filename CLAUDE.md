# H2Go — Android hydration tracker

Simple Android app to track daily water intake: one tap adds a glass, from the app or a home screen widget.
Coding rules are in @CODING_GUIDELINES.md. This file holds the durable project facts for Claude.

This repository is self-contained: it never assumes any other checkout exists on the machine.

## Modules

- `:h2go-app` — the application: UI, navigation, DI, persistence, widget.
- `:onboarding` — onboarding feature module.
- `:tracking` — daily records and glasses: persistence, use cases and the Today screen. Settings go through its `ApplyPreferencesUseCase`, which keeps the target of today in step.
- `:preferences` — preferences feature module.
- `:design-system` — `H2GoTheme`: brand colors, fonts and typography. Brand reference: `design/brand.html`.
- `:lucide-icons` — generated `ImageVector` extension properties for Lucide icons.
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

## Facts that bite

- Dependency versions live in `gradle/libs.versions.toml`.
- Koin 4 is the DI container.
- There is no remote API: business logic lives in the app's own domain layer (use cases), not in a backend.
- Build and coverage checks run in CI (`.github/workflows/`); keep them green.

## Testing

- No mocking library: tests use hand-written fakes (e.g. `FakeUserPreferencesRepository` in `onboarding/src/test`) and exercise real use cases and ViewModels behind them. Assert on behavior (state, emitted events, stored data), not on calls.

## Attribution

- Do not add Claude co-author or attribution trailers to git commits.
- Do not add a "Generated with Claude Code" or similar footer to pull request bodies.
- Do not add a generated-by footer to GitHub issues, either.
