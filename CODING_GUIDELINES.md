# Coding guidelines

Rules for this codebase, for humans and agents alike. Durable project facts and commands live in `CLAUDE.md`.

## Formatting

- `.editorconfig` is the single source of truth for style. Kotlin: 4-space indent, max line length 120.
- Do not reformat unrelated code in a change.
- Run `./gradlew detekt` before committing Kotlin changes.
- Before committing Kotlin changes, if Android Studio is running with the project open, run `android studio analyze-file <path>` (with `--project <name>` when several projects are open; `android studio check` lists them) on each changed file and fix its warnings, unused imports first. Skip this silently when Android Studio is not running. Android Studio indexes only the open project's main checkout, so a file in a git worktree reports "No issues found!" whatever it contains: run the check on the main checkout after the merge, not as proof for the worktree.

## Copy

Applies to every user-facing string: `strings.xml` resources and the store texts under `fastlane/metadata/`.

- Apostrophes are curly (`’`) in English and French, never straight (`'`). Do not escape them as `\'`: the curly form needs no escape.
- Single quotes are curly too (`‘…’`).
- Double quotes: curly (`“…”`) in English; French uses guillemets with a no-break space inside (`« … »`).
- French: a no-break space (U+00A0) before `;`, `?`, `!` and `:`, so a line break never separates them from the word. The brand `H₂Go!` keeps its own `!`.
- Spell the brand `H₂Go!` (subscript 2) in copy, never `H2Go`. Exception: the Play Store titles (`fastlane/metadata/store/*/title.txt`) spell `H2Go!` with a plain 2, because search matches what people type, and a subscript 2 does not match it (#35).
- Choose French words that cannot be misread: no `boire` alone for "drink water" (it also means "drink alcohol"); use `s’hydrater`.
- XML license headers are not user-facing and keep their straight quotes.

## Kotlin

- Prefer immutability; `data class` for value types and models; expression bodies when they stay readable.
- Prefer `sealed interface` over `sealed class`; nest implementations inside the interface; use `data object` for singletons inside it.
- Exhaustive `when` over enums and sealed types: no `else` fallback, so refactors break at compile time.
- Update `Flow` state with `flow.update { it.copy(...) }`.
- Named arguments whenever a boolean or nullable positional could be misread.
- Multi-line parameter lists with a trailing comma once they no longer fit on one line.
- No wildcard imports.
- Nullability: never `!!`; handle the `null` case or make the type non-null upstream.
- `suspend` functions over callbacks. Rethrow `CancellationException`; never catch `Error`. Do not use `runCatching` around suspending calls: it swallows `CancellationException`.

## Comments

- Code states *what*; a comment exists only to state *why*.
- No comment excusing a poor implementation or documenting a workaround: fix the implementation.
- Comments are legitimate for behavior outside our control (platform quirks, external contracts) and for non-obvious intent.
- KDoc only on public APIs where the signature does not tell the story.

## Architecture & layering

- Layers: UI (composables) → presentation (ViewModels) → domain (use cases, models, repository interfaces) ← data (repository implementations, persistence, mappers).
- Import rules, enforced by the `CleanArchitectureBoundaryRule` detekt rule: `domain` imports neither `presentation`, `data` nor `ui`; `presentation` imports neither `data` nor `ui`; `ui` and `navigation` import neither `domain` nor `data`; `data` may import `domain`.
- A feature's packages: `presentation`; `domain` (use cases, `model`, repository interfaces); `data` (repository implementations, `entity`, mappers); `ui` (screens, with sub-composables in `ui/component`); `di`; `navigation` when the feature has routes.
- Domain is pure Kotlin with no Android dependencies. It holds the business logic: keep it there and unit-test it without Android. Use cases depend on repository interfaces only.
- ViewModels call use cases, never data sources or repository implementations directly. They shape domain results into UI state; decisions that depend only on domain data go in use cases.
- Data layer implements the domain repository interfaces and converts persistence types (entities, preferences) to domain models at the boundary, through dedicated mapper classes. Never expose data types to domain or presentation.
- Composables only render state and forward callbacks.
- Platform APIs (intents, notifications, clipboard, sharing, widget updates) go through a small wrapper, not called from screens.

## ViewModels

- Do not bootstrap state in `init {}`. Start with an `Idle` or `Loading` default and expose a `loadXxx()` function that the UI (or a test) calls.
- Model screen state as one sealed `UiState` interface (`Idle | Loading | Ready(...)`, plus error or empty states as needed). State must describe the whole screen at any moment.
- Public APIs use action verbs (`loadXxx`, `refresh`, `submit`), not `onXxx`. `onXxx` names are for callbacks.
- Public functions launch coroutines in `viewModelScope`. Internal and private helpers do not start coroutines, and updates to `UiState` for one piece of work come from one place, so the sequence of states stays predictable.
- Persistent state goes in `StateFlow`. One-shot events (snackbar, navigation, alert) go in `SharedFlow`, never in state.
- Inject the use cases the ViewModel needs. When mapping domain models to presentation models is complex, extract a dedicated mapper and inject it too.
- Presentation models never reach the domain layer: convert them before calling a use case.

## Compose UI

- Each screen has two composables: a stateful entry point (`viewModel` injected, `collectAsStateWithLifecycle()`) and a stateless one taking `(uiState, callbacks…)`. Previews and UI tests use the stateless one.
- Previews: one per meaningful `UiState` variant, in light and dark, through a `PreviewParameterProvider`.
- Extract sub-composables into `ui/component` when a screen gets large enough that its tests or previews become hard.
- All user-facing text goes through string resources.
- Use Material 3 components and `MaterialTheme` roles rather than literal colors, shapes, and sizes where a token fits.
- Snackbar, not Toast, for in-app feedback.
- Screens use `H2GoScaffold`, never the Material `Scaffold`: it keeps the end of the content away from the navigation bar. Detekt enforces it.
- Rows of a list are `ListItem`s in the segmented style, grouped with `H2GoListGroup`. Do otherwise only when the design asks for it.
- A row that turns something on or off is an `H2GoSwitchItem`: the whole row is the switch, so screen readers read its label.
- A bottom sheet is an `H2GoBottomSheet`, never the Material `ModalBottomSheet`. Detekt enforces it. After a choice, end it with the `close` it provides, so that it slides out.
- `H2GoStateContent` cross-fades between the variants of a `UiState`.
- Every screen stays usable in landscape on a phone and with the largest font: what does not fit scrolls, and nothing sits under the camera cutout or a side navigation bar.
- A screen on a dark background in both themes uses `H2GoImmersive`. Text and icons inherit their color from it: do not set it at each call site.
- Visible changes are animated, with durations from `H2GoMotion`. Detekt reports any other duration and the default timings of Compose. The `compose-motion` skill says how.

## Icons

- Lucide only, never Material Icons (no `androidx.compose.material.icons` imports).
- Add an icon by editing the `ICONS` manifest in `tools/lucide/generate-lucide-icons.mjs` and running the generator. Generated files are never hand-edited.
- Stroke width is 2 (Lucide's default) around 24 dp. Use `"<id>#light"` (1.5) for icons of 48 dp and more, and `"<id>#bold"` (2.5) to mark a selected item.

## Loading indicators

- Use `H2GoLoadingIndicator` (`:design-system`), never Material's `CircularProgressIndicator` or `LinearProgressIndicator`. Detekt enforces it.
- Pick by situation:

| Situation | Indicator | Size | Color |
|---|---|---|---|
| Button, row or other small spot | `FallingDrops` | 24 dp | Single: follows `LocalContentColor`, do not pass one |
| Screen or large area loading (default) | `RockingGlass` | 48 dp and more | `multiColor()`, or `monoColor()` on a colored container |
| Calm, longer wait in an empty area | `DropRipple` | 64 dp and more | Single: `primary` by default |
| Progress is known | `FillingDroplet` | 24 dp and more | `multiColor()`, or `monoColor()` on a colored container |

- Never fake a value for `FillingDroplet`: without a real progress, use another one.
- One indicator at a time on a screen. Keep the label of a button visible beside its indicator.
- Wait `H2GoMotion.INDICATOR_DELAY` before showing an indicator when the work is usually faster, so it does not flash. `H2GoLoadingArea` does it for a whole screen.
- See them all in the design system tab of the developer menu (debug builds). A new indicator or variant is added there, to this table and to `design/brand.html`.

## Dependency injection — Koin

- Koin DSL: one module per feature, composed in the app module.
- ViewModels via `viewModel { }`; screens get them with `koinViewModel()`.
- In tests, use `KoinTestRule` to swap modules when DI is part of the tested code.

## Tests

- Every change that adds or alters behavior ships its test in the same change: a new ViewModel, repository, mapper, parser, use case or notifier, or a new branch in one (a null-safe call, an elvis, an `if`). A bug fix starts with a test that fails without the fix. A refactor that keeps behavior needs no new test, but must not drop the tests that guard it.
- Test behavior through the seam the app uses (ViewModel, repository, parser), not implementation details.
- Name tests with backtick sentences in Given/When/Then form: ``given A, when B, then C should D``. Use `// Given`, `// When`, `// Then` comments in the body.
- Stack: JUnit 5 (`@Test`; `@ParameterizedTest` with `@MethodSource` when only data varies), AssertJ assertions (not JUnit's), kotlinx-coroutines-test. Versions live in `gradle/libs.versions.toml`.
- Locations: JVM tests in `src/test`; tests that need an Android device or emulator in `src/androidTest`. Room runs on the JVM, so database tests stay in `src/test`; `preferences/src/test` has examples.
- Fakes over mocks. No mocking library: no Mockito, MockK or Turbine. Fakes are hand-written, implement the domain repository interfaces and keep their data in memory (e.g. `FakeUserPreferencesRepository`). Run real use cases and ViewModels on top of them, and assert on observable behavior (state, emitted events, stored data), not on calls.
- Coroutines: `runTest`, never `runBlocking`. ViewModel tests: apply `MainDispatcherExtension` from `:test-util`, call `advanceUntilIdle()` in the `Then` section before asserting, and opt in with `@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)`.
- Compose UI tests: `runComposeUiTest` in each test, in JUnit 5 with no rules, instead of `createComposeRule`. They run on the JVM in `src/test`. A composable that needs navigation, DI or a ViewModel is tested through its stateless variant.
- Coverage floors are enforced by Kover. An exclusion in `build.gradle.kts` is acceptable only when all of these hold:
  - the code needs an Android runtime (framework components, Glance widget, Compose UI, generated code);
  - its decisions live in a tested function outside the excluded class;
  - the exclusion line has a comment naming the reason;
  - the user agreed to it before it is added: say so in the change description, and do not exclude code only to pass the floor.
- Aim for a very high coverage rate. The command is in `CLAUDE.md`.
</content>
