---
name: mvvm-screen
description: Use when adding or changing a screen, its ViewModel, its UI state or its data flow in H2Go (ViewModel, UiState, composable and the data it reads or writes).
---

# MVVM screen

Checklist for a screen. CODING_GUIDELINES has the full rules; this is the order to work in.

## Where logic goes

- Business rules (goal progress, daily totals, reminders): a use case in the domain layer, unit-tested without Android.
- Mapping from data types (DB entities, preferences) to domain models: a mapper in the data layer.
- Formatting and screen-only decisions (labels, flags, presentation grouping): the ViewModel, which calls use cases.
- Compose: rendering and Activity-bound effects only. No clock, no direct data-layer access.

## UI state

- One immutable sealed `UiState` per screen (`Idle | Loading | Ready(...)`, plus error or empty when the screen can reach them). It describes the whole screen at any moment.
- Derived flags (refreshing, can-submit) are computed in the ViewModel, not in the composable.

## ViewModel

- No `init {}` bootstrapping: expose `loadXxx()`; the UI calls it.
- Public functions start coroutines in `viewModelScope`.
- Persistent state in `StateFlow`; one-shot events (snackbar, navigation) in `SharedFlow`.

## Composable

- Stateful entry point (`koinViewModel()` + `collectAsStateWithLifecycle()`) delegating to a stateless `internal` composable taking `(uiState, callbacks…)`.
- `Loading` and in-progress states use `H2GoLoadingIndicator`; pick the variant from "Loading indicators" in CODING_GUIDELINES.
- Previews on the stateless composable, one per `UiState` variant, light and dark.
- `H2GoScaffold` for the screen, `H2GoListGroup` with `ListItem` or `H2GoSwitchItem` for rows, `H2GoBottomSheet` for a sheet, `H2GoImmersive` for a full-screen dark background.
- `H2GoStateContent` between `UiState` variants. Content that comes and goes is animated too: follow the `compose-motion` skill.

## Tests

- ViewModel tests with fake use cases or repositories at the boundary. Behavior-first backtick names, Given/When/Then.
- "Nothing happens" claims need a trip wire (a fake that throws), not a counter.
- Test-stack specifics: "Testing" in CLAUDE.md and "Tests" in CODING_GUIDELINES.
- Navigation is an event: never call a navigation callback while composing.
