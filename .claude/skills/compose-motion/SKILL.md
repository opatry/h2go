---
name: compose-motion
description: Use when adding or changing anything that appears, disappears, moves, changes value or navigates in an H2Go Compose screen (lists, conditional content, loading to ready, selection, icons, screen transitions), even if the task does not mention animation.
---

# Compose motion

Nothing a user can see change should snap, unless it is listed under "Do not animate". Motion is subtle: it explains
what changed, it does not decorate.

## Pick the API

| What changes | Use |
|---|---|
| Content appears or disappears | `AnimatedVisibility`: fade, plus expand/shrink when the neighbours have to move |
| One content replaces another (empty to filled, tabs) | `AnimatedContent` or `Crossfade` |
| A `UiState` variant replaces another (loading to ready) | `H2GoStateContent` |
| A bottom sheet closes after a choice | the `close` of `H2GoBottomSheet`; dropping it from the composition makes it vanish |
| Items of a lazy list or grid | stable `key` and `Modifier.animateItem()` |
| Items of a plain `Column` | `AnimatedVisibility` per item; keep a leaving item composed until it is gone |
| A size changes with its content | `Modifier.animateContentSize()` |
| A value changes (color, size, offset, progress) | `animate*AsState`; several values together: `updateTransition` |
| A selection moves | one indicator that slides to the new place, not one that disappears and another that appears |
| An icon changes state | cross-fade; morph only when both shapes share their structure |
| A gesture drives the value | `Animatable`, `snapTo` during the drag and `animateTo` on release |
| A step of a path opens | the horizontal push, default of `MainNavigation` |
| Peer screens switch | `peerTransitions()`, a cross-fade |

## Rules

- Durations come from `H2GoMotion`, and the default timings of Compose are not used: set `enter` and `exit`,
  `transitionSpec` or `animationSpec`. Detekt enforces both. An ambient loop keeps its own period, and a `spring` is
  fine where the motion follows a gesture or a selection.
- With `AnimatedContent`, set `contentKey` to what makes the content different. Without it, each new value of a state
  object restarts the transition.
- Do not run the entry animation for content that was already there when the screen opened (see `FullGlass`).
- Read animated values in the draw or layout phase (`graphicsLayer {}`, `drawBehind {}`, `offset {}`) when they change
  every frame.
- Change the data at once and animate afterwards. A change made at the end of an animation is lost when the user leaves
  before it (see `GlassGridState`).
- Animation state of a lazy item that must survive scrolling lives outside the item, which is dropped off screen.
- Every new route supports predictive back: use the transitions of `Transitions.kt`, with no `BackHandler` to pop.
- Compose follows the animation setting of the device. The final state must be right with animations off, so never make
  logic wait for a fixed delay.

## Do not animate

- Text the user is reading or stepping quickly, such as the value of a stepper.
- The switch between light and dark theme: every color changes at once.
- Data for effect: a bar grows because its value changed, not because it was selected.
- Two signals for one change. Pick the clearest one.

## Check

- Look at it on a device in both directions: appearing and disappearing, forward and back.
- Tap fast during the animation: the final state must be the last one asked for.
