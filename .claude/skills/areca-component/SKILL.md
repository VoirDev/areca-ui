---
name: areca-component
description: How a component in Areca UI is written and changed — the module and package it joins, the XStyle and XSize model, parameters and slots, Kotlin style and KDoc, changes to the public API, deprecation and removal, the tests a change needs, its playground page and the checks before a pull request. Use when adding, changing, fixing or reviewing Kotlin code in ui/, flow/, standalone/ or playground/ of this repository.
---

# Writing Areca components

Decide what to build and how it looks with `areca-design` first; finish with `areca-docs`. This
skill covers the code between them.

## Where it goes

| It is | It goes to |
| --- | --- |
| A general component | `ui/foundation`, in the package of its family (`foundation.badge`, `foundation.field`) |
| A component that needs a dependency most apps do not have, or a domain of its own | Its own `ui/` module, as `datetime` is for `kotlinx-datetime` |
| A part of a sign-in, profile, attachments or gallery screen | The flow module; [flow/FLOWS.md](../../../flow/FLOWS.md) is its contract |

The full rules are in [docs/maintainers/architecture.md](../../../docs/maintainers/architecture.md).
A new module, package family or dependency is agreed in the issue first. `foundation` takes no
dependency beyond Compose, and nothing imports Material.

## The component model

Every component is configured the same way, as
[docs/customising.md](../../../docs/customising.md) describes to users:

- **`XStyle`** holds colours, shape and indication; **`XSize`** holds paddings, gaps, type, minimum
  bounds and the touch target. Both are `@Immutable` data classes.
- The companion has `Default`, named presets, and `default(...)`, whose every parameter defaults to
  the theme.
- `LocalXStyle` and `LocalXSize` are nullable locals that `ArecaThemeProvider` seeds. Leave a local
  `null` when the style depends on the surface the component is drawn on.
- Other `ui` modules have locals of their own, which the provider does not seed.

```kotlin
@Composable
public fun IndicatorDot(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: IndicatorDotSize = LocalIndicatorDotSize.current ?: IndicatorDotSize.Medium,
    border: BorderStroke? = null,
    contentDescription: String? = null,
)
```

Parameters and behaviour:

- Order: required values, `modifier`, everything optional, the main content slot last.
- State is hoisted: `value` with `onValueChange`, `visible` with `onDismiss`. A `rememberXState` is
  only for state that belongs to the screen.
- A slot beats a boolean where a slot is plausible. A boolean is for exactly two shapes.
- A nullable callback means something when it is `null`: no action, no touch target.
- An interactive component takes `interactionSource: MutableInteractionSource? = null` and draws
  feedback through its style's indication. Never `Modifier.clip` it: the clip crops the focus ring.
- `modifier` goes on the outermost element, once.
- A built-in word has an English default the app can replace, through a parameter or a labels type
  such as `ArecaLabels`. Never concatenate translated words with hard-coded separators.
- Roles, states and spoken actions are set inside the component. A gesture has an equivalent for the
  keyboard and for a screen reader.
- Metrics are fields of `XSize`; colours come from the theme. No literal of either in drawing code.

**Before writing,** read the nearest component of the same family and follow its file layout.

## Kotlin style

- Visibility is as narrow as possible: `private`, then `internal`. Modules use `explicitApi()`, so
  each `public` is a decision. Never widen visibility for a test.
- `val` and read-only collections; mutation stays with its owner.
- No `!!`. Use `require` for a caller's contract, `check` for an impossible state, an early return
  for allowed absence.
- Named arguments for ambiguous values, booleans above all. Booleans read as predicates.
- Exhaustive `when` over sealed types and enums, without `else`.
- A file is named after its component or subject; no `Utils` or `Common`. Files with platform code
  carry the suffix (`X.android.kt`, `X.ios.kt`). `expect`/`actual` only for a real platform boundary.
- Coroutines have an owner: `rememberCoroutineScope`, `LaunchedEffect` or the caller. No
  `GlobalScope`; never swallow `CancellationException`.
- KDoc on every public declaration says what the signature cannot: the contract, units, what `null`
  means, what a screen reader hears, when to use another component. Changed behaviour changes its
  KDoc in the same commit.
- An inline comment explains why, never what. A workaround says what it works around.

Match the formatting of the file you edit, and do not reformat code the change does not touch.

## Changing the public API

The dumps in each module's `api/` directory record the public API. Each line a pull request adds is
a promise to support it; each line it removes or changes can break an app.

1. Keep everything `internal` that a user does not need.
2. After an intended change, run `./gradlew updateLegacyAbi` on macOS and commit the dumps. Without
   a Mac, say so in the pull request and a maintainer updates them.
3. Read the dump diff. It shows exactly the intended change; explain it in the pull request. Never
   run the task only to make `check` pass.

| Change | Release |
| --- | --- |
| A fix with the same API and documented behaviour | Patch or later |
| New API, added compatibly | Minor or later |
| A parameter added to a public function, or a property to a public data class | Minor or later: source keeps compiling, but binaries break. Has a default, and the changelog says to rebuild |
| A removed or renamed declaration, or a changed type | Minor or later, only after deprecation |

### Deprecate, then remove

A public declaration is deprecated in one minor release and removed in the next minor release at the
earliest.

```kotlin
@Deprecated(
    message = "Named for what it draws. Removed in 1.6.",
    replaceWith = ReplaceWith("ChipStyle.outlined()", "dev.voir.areca.foundation.badge.ChipStyle"),
)
public fun ChipStyle.Companion.bordered(): ChipStyle = outlined()
```

- The message says what to use instead and the release that removes it.
- A rename keeps the old name as a deprecated declaration that calls the new one. A removed
  parameter keeps a deprecated overload that still takes it.
- The deprecated declaration keeps working until it is removed.
- The changelog lists it under `Deprecated`, later under `Removed`, with the replacement under
  `Migrating`.
- `@ExperimentalArecaApi` declarations may change or go in any minor release without deprecation.
  Use it for an API whose shape is still open, not to avoid this rule.

## Tests

| Change | It needs |
| --- | --- |
| Bug fix | A test that fails without the fix |
| Logic: measuring, state, formatting | A test in `commonTest` |
| Gestures, focus, what a screen reader reads or sets | A Compose `ui-test` in `jvmTest` |
| New component or variant | Its playground page or variant, rendered in light and dark |
| Colour or spacing only | Renders before and after in the pull request; no test |

- Name a test as a sentence of behaviour in backticks, without commas: Kotlin/Native rejects them.
- Move logic out of the composable into an `internal` function, so `commonTest` reaches it.
- One scenario per test, on what a user or caller observes. No real delays; drive the test clock.
- Run the smallest task while working: `./gradlew :ui:foundation:jvmTest`.

## The playground page

Every public component has a page, and it is the reference for the look.
[playground/SHOWCASES.md](../../../playground/SHOWCASES.md) is the contract: file name, section order,
controls, registration, checklist. Pages are built from published components as an app would; apply
`areca-ui-v1` to them.

For the renders, add or extend a `*RenderTest` in `playground/src/jvmTest`, in light and dark, and
run it; the PNGs are written to `playground/build/screens`. Open them and look before attaching them.

```bash
./gradlew :playground:jvmTest --tests '*StatusRenderTest'
```

## Icons

Library modules never depend on `:standalone:icons`. A component that draws an icon declares it in
`bundledIcons` and runs `syncBundledIcons`; see
[CONTRIBUTING.md](../../../CONTRIBUTING.md#bundled-icons). Never edit a bundled copy.

## Before the pull request

```bash
./ci/verify
```

- iOS compiles only on macOS, and the checks of an ordinary pull request run on Linux. If you did
  not build for iOS, say so in the pull request; a maintainer builds it on a Mac before merging.
- Say what was not tried: a device, a screen reader, right to left.

## Checklist

- [ ] The component sits in the right module and family; no new dependency was slipped in.
- [ ] `XStyle`, `XSize`, their locals and the parameter order follow the model.
- [ ] No literal colour or metric in drawing code; no clip on an interactive element.
- [ ] Words can be replaced; roles, states and gesture alternatives are set inside.
- [ ] The dump diff shows only the intended change, explained in the pull request.
- [ ] Nothing public was removed or renamed without an earlier deprecation.
- [ ] The tests in the table exist, and a fix has the test that reproduced it.
- [ ] The playground page is complete, and its light and dark renders were looked at.
- [ ] KDoc is true; `areca-docs` was applied; `./ci/verify` passes.
