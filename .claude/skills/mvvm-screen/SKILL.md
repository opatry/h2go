---
name: mvvm-screen
description: Use when adding or changing a screen, its ViewModel, its UI state or its data flow in H2Go (ViewModel, UiState, composable and the data it reads or writes).
---

# MVVM screen

Checklist for a screen, in the order to work in. The rules themselves are in CODING_GUIDELINES: "ViewModels", "Compose UI", "Architecture & layering" and "Tests".

## Where logic goes

- Business rules (goal progress, daily totals, reminders): a use case in the domain layer, unit-tested without Android.
- Mapping from data types (DB entities, preferences) to domain models: a mapper in the data layer.
- Formatting and screen-only decisions (labels, flags, presentation grouping): the ViewModel, which calls use cases.
- Compose: rendering and Activity-bound effects only. No clock, no direct data-layer access.

## UI state

- Derived flags (refreshing, can-submit) are computed in the ViewModel, not in the composable.

## Composable

- Previews on the stateless composable, one per `UiState` variant, light and dark.
- `H2GoStateContent` between `UiState` variants. Content that comes and goes is animated too: follow the `compose-motion` skill.

## Tests

- ViewModel tests run real use cases on fake repositories.
- "Nothing happens" claims need a trip wire (a fake that throws), not a counter.
- Navigation is an event: never call a navigation callback while composing.
