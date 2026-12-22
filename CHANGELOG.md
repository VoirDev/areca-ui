# Changelog

All notable changes to the Areca libraries. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

Versions are `MAJOR.MINOR.PATCH`. A patch release keeps the public API. A minor release may remove
API that an earlier minor release deprecated, and may change a documented default or look; each such
change is listed here with its replacement under `Migrating`.

## Unreleased

### Added

- `foundation`: `ReorderableColumn`, rows the user puts in order by dragging the `ReorderHandle` in
  each: the lifted row follows the finger, the rows it passes step aside, and `onMove(from, to)`
  comes once on release. A focused handle moves its row one place with Up and Down, and a screen
  reader offers Move up and Move down. Separators hide while a row is lifted. Worded by
  `ReorderableColumnLabels`, once through `LocalReorderableColumnLabels`.
- `foundation`: `SuggestionField`, free text with suggestions in a panel floating under it — the
  user's recent values on focus, matches as they type — that takes the typed text as it is when none
  fits. The caller passes the matching `SelectOptionSection`s and `loading`; the panel keeps its size
  while open, keeps the rows under a loading line, pins a "Use “…”" row (`onUseTyped`), and closes on
  a pick, the keyboard's action, Escape or a press outside. It opens once the keyboard has settled
  and the page has scrolled to fit it, picks its side once, keeps its height above the field, and
  stops short of the keyboard and `BaseLayout`'s bars. The app draws the rows through `row`
  (`SuggestionRow`), with `SuggestionFieldDefaults.Row` as the stock one. Worded by
  `SuggestionFieldLabels`, once through `LocalSuggestionFieldLabels`.
- `foundation`: `BottomActionBar(onBack = …)` makes the bar a step of a flow: a back button at the
  start, the action at its own width at the end, and the `leading` slot between them for the step's
  status, which wraps and ellipsises before either button gives way.
- `charts`: `ColumnChartSegment(dashed = true)` draws one part of a `ColumnChart` bar as a dashed
  outline over a faint fill — an amount still expected on top of the actual one.

### Fixed

- `foundation`: a `DropdownPopup`, and every menu card and tooltip drawn with it, no longer sticks to
  the window's edge. It keeps `DropdownPopupSize.screenMargin` clear on every side — the screen
  gutter by default, so a menu from a bar's ⋯ lines up with the page's content — is never wider than
  the window less that margin twice, and opens on the other side of its trigger before it would come
  closer to the top or bottom edge. A tooltip keeps 8dp. `DropdownPopupSize` gains `screenMargin`.
- `foundation`: a dropdown's shadow no longer snaps on after it fades in. On Android a shadow
  inside a fading layer is not drawn; the card now turns opaque halfway through its motion and only
  then does its shadow rise, in reverse as it closes.
- `foundation`: a `Chip`'s remove cross no longer grows the chip. It reserved a 48dp target inside
  the capsule, drawing a 28dp chip 60dp tall beside a toggle or a press; a finger still hits it a
  little beyond its glyph.
- `foundation`: a focused field scrolls fully into view — its box, the room for a label above it
  and a gap under it — when it takes focus and again once the keyboard settles, so a bottom bar or
  the keyboard no longer covers its lower part. `Field`, every field drawn on it and `FieldRow`
  do this without app code; before, only the line with the cursor was kept in view, flush against
  the bar.
- `foundation`: a `FieldGroup` scrolls into view whole while anything in it holds focus — its label,
  the control, what its slot draws under the control and its message — so chips under a field no
  longer stay under a bottom bar or the keyboard. A field inside the group reveals nothing of its own.
- `keyboard`: a key press vibrates on iOS. Keys asked for `HapticFeedbackType.KeyboardTap`, which
  Compose plays nothing for on iOS; there they now ask for `HapticFeedbackType.VirtualKey`, a light
  tap. Android keeps the keyboard tap.
- `keyboard`: on iOS the first key press no longer holds the screen. Compose plays a key's tap with
  a feedback generator it never prepares, so the first tap readied the haptics on the spot, which
  run from Xcode held the main thread for about two seconds. The first keyboard shown in a run now
  prepares a light impact after its first frame.

### Changed

- `foundation`: `ChipSize.touchTarget` sets the room a pressable `Chip` reserves around itself, as
  `BadgeSize.touchTarget` does for a badge. `ChipSize.default` reserves the sizing's touch target —
  48dp under touch, none under a pointer, where a chip reserved 48dp under both before. Pass
  `touchTarget = 0.dp` for chips that wrap onto several lines with the same gap down as across.
- `foundation`: `ChipSize`, `DropdownPopupSize` and `BottomActionBar` take new parameters with
  defaults; `BottomActionBar`'s `leading` stays last, so a trailing lambda still fills it. Calls
  compile unchanged; code compiled against an earlier version must be rebuilt.
- `foundation`: the `DropdownPopupSize` constructor takes `screenMargin`; see Migrating.

### Migrating

- A `DropdownPopupSize(…)` built with its constructor passes `screenMargin`, or is built with
  `DropdownPopupSize.default(…)`, which keeps the screen gutter.

## 1.2.0 - 2026-11-27

### Added

- `foundation`: `AdaptiveMenu(state, groups = …)` draws actions in groups, one full-width hairline
  between groups and none inside one, with destructive actions moved to a last group in the danger
  ink. `presentation` picks its form on every window: `AdaptiveMenuPresentation.Dropdown`, the
  default, a card hanging from its trigger, or `AdaptiveMenuPresentation.Sheet`, a sheet from the
  bottom edge. `LocalAdaptiveMenuPresentation` sets it for an app. `AdaptiveMenuStyle`
  and `AdaptiveMenuSize`, with `LocalAdaptiveMenuStyle` and `LocalAdaptiveMenuSize` (`null` unless
  provided), give the card's shape (the surface shape), lift (`elevation.md`), outline (none),
  width (248dp) and its rows — control-height `ListItem`s with the glyph at the far end or, with
  `AdaptiveMenuIconPosition.Leading`, before the label.

- `foundation`: `AdaptiveNavigation(navigationVisible = false)` hides the rail, sidebar, edge column
  or bottom bar and gives the content the whole window. The navigation slides away and back on the
  theme's motion tokens, and the content keeps its place in the composition, so a navigation host
  inside it keeps its state.
- `foundation`: `AdaptiveNavigation(compactNavigation = CompactNavigation.None)` draws no navigation
  on a compact width or a compact height (a phone on its side), for an app whose phone screens reach
  each other themselves. `CompactNavigation.Bar`, the default, keeps the `TabBar` or `bottomBar` and
  the label-less rail.
- `foundation`: `AdaptiveNavigationLayout.None`, what the content of `AdaptiveNavigation` reads when
  no navigation is drawn.
- `keyboard`: `KeyboardKeys(maxKeyHeight = …)` fills the height the keys are given, from
  `KeyboardSize.keyHeight` up to `maxKeyHeight`, and places the grid at the bottom of a taller space.
  The default, `Dp.Unspecified`, keeps every key at `KeyboardSize.keyHeight`.
- `datetime`: the calendar title steps out from the days to the twelve months of the year
  (`CalendarLevel.Months`) and to a page of twelve years (`CalendarLevel.Years`). A tap on a tile is
  the choice; Escape or the tile already shown returns unchanged. `CalendarState` gains `level`,
  `zoomOut()`, `showDays()`, `selectYear()`, `selectMonth()`, `browsedYear`, `browsedYears`,
  `browseBackward()`, `browseForward()` and their `can…` flags; `CalendarScope` gains `level`,
  `goBack()`, `goForward()`, `zoomOut()` and `showDays()`.
- `datetime`: `Calendar(markers = …)` and `DateRangeCalendar(markers = …)` draw a `CalendarMarker`
  under each day — `Dots`, `Count`, `Icon`, `Label`, `Load` or `Custom` — in a row every day keeps,
  so markers never sit on the selection. On a filled tile they take the selected day's ink.
  `monthMarkers` does the same for month tiles; `CalendarDay(marker = …)` overrides one day.
- `datetime`: `Calendar(fixedWeekCount = false)` animates its height between months, following a
  swipe as well as the chevrons. The `MonthHeader` title slides with the month it names.
- `datetime`: `CalendarState.fold(anchor, animationSpec)` folds a calendar's days to one week;
  `unfold(animationSpec)`, `snapFoldTo(fraction)` (a fold under the finger), `animateFoldTo(anchor)`,
  `isFolded`, `foldFraction` and `foldAnchor` go with it. The fold moves in layout, without
  recomposing the grid.
  Folded, the chevrons and `CalendarScope.goBack()` / `goForward()` step a week, announced with the
  new `CalendarLabels.previousWeekAction` and `nextWeekAction`.
- `datetime`: `CalendarAgenda`, a compact month joined to a long, scrolling day-by-day list the app
  draws (`dev.voir.areca.datetime.calendar.agenda`). Tapping a day scrolls its group up and flashes
  its heading; scrolling picks the day whose heading is pinned at the top; on a compact window the
  calendar collapses to the selected week with the list's scroll, like a collapsing top bar; from a
  medium window the calendar is a card beside the list. With `CalendarAgendaState`, `rememberCalendarAgendaState`,
  `CalendarAgendaDayScope`, `CalendarAgendaStyle`, `CalendarAgendaSize`, `CalendarAgendaLabels` and
  their locals.
- `datetime`: `MonthHeader(actions = …)` draws controls of your own before the chevrons.
- `datetime`: `CalendarLegend(items)` with `CalendarLegendItem(color, label)`, the key to a calendar's
  dot markers; styled by the new `CalendarStyle.legendLabel` and `CalendarSize.legendDotSize`,
  `legendTextStyle`, `legendSpacing`, `legendItemSpacing` and `legendPadding`.
- `datetime`: `CalendarSize.maxDayHeight` caps a day's square; past it the cell is wider than tall
  and its circle stays round. `CalendarSize.Compact` caps days at 40dp.
- `datetime`: `CalendarStyle.dayShape` — `CalendarDayShape.Circle` (the default) or `Tile`, a fill
  over the whole cell for days that carry a price or a count.

### Fixed

- `foundation`: a `Section` takes the screen gutter of the place it is drawn. Section sizes built
  once at the theme's root — an app's `LocalSettingsSizes` in its component defaults — kept the
  window's gutter, so a section in a narrower pane (a `ContentColumn` on a tablet) sat 8dp further in
  than the content beside it. An `outerPadding` the app sets is kept as it is.
- `foundation`: a `FlowModal` measured without a height limit — as an iOS dialog's layer can be for a
  frame while the window turns — no longer crashes with "Can't represent a width of … and height of …
  in Constraints"; its body is left unlimited instead of taking the header and footer from the
  unlimited height.
- `foundation`: `AdaptiveNavigation` no longer recreates its content when the form changes — a
  resize, a turned tablet, an unfolded foldable, the sidebar toggled, the navigation hidden. The
  content is moved, so `remember` and `rememberSaveable` state inside it, a navigation host's
  included, survives.

### Changed

- `foundation`: every `FlowModal` stops at `AdaptiveDefaults.ReadableWidth` (640dp), centred on the
  bottom edge of a wider window: `FlowModalSize.maxWidth` and `FlowModalSize.default(maxWidth = …)`
  default to it instead of `Dp.Unspecified`. `ConfirmSheet`, `SelectFlowModal` and `AdaptiveMenu`'s
  sheet follow. A phone is narrower than the cap and is unchanged; `maxWidth = Dp.Unspecified` spans
  the window as before.
- `foundation`, `profile`, `attachments`: no component turns into a dialog by window any more.
  `ConfirmSheet`, `BirthdayRow`'s calendar, `AvatarSourceSheet`, every `attachments` sheet and
  `SupportingPane`'s sheet below 920dp are a `FlowModal` on every window, where from an expanded
  window up they were a centred `Dialog`. Whether a question is a sheet or a dialog is the app's
  choice: `ConfirmationDialog` and `Dialog` are the centred forms.
- `foundation`: `AdaptiveMenu` keeps one form on every window. `AdaptiveMenu(state, actions = …)`,
  `AdaptiveToolbar`'s overflow and `EdgeColumn`'s More follow `LocalAdaptiveMenuPresentation` —
  a card at the trigger unless the app provides `AdaptiveMenuPresentation.Sheet` — where they were a
  sheet under touch below an expanded window and a dropdown otherwise.
- `media`: a picture peeked with `ZoomBehavior.Peek` moves toward the window's centre as it grows,
  reaching it at twice its size, instead of growing around its frame; a picture at the top of the
  screen no longer spills off the top. It still follows the fingers and springs back onto its frame.
- `foundation`: a `DropdownPopup` grows in with a short fade and scale from the corner that touches
  its anchor — on the side it opened on, after a flip — and shrinks back into it when it closes,
  staying composed until that exit has run (`motion.fast`). It ignores presses while it leaves.
  Under `ArecaMotion.reduceMotion` it appears and goes at once, as before.
- `foundation`: an exhaustive `when` over `AdaptiveNavigationLayout` needs a `None` branch.
- `foundation`, `keyboard`: `AdaptiveNavigation` and `KeyboardKeys` take new trailing parameters
  with defaults. Calls compile unchanged; code compiled against an earlier version must be rebuilt.
- `datetime`: `CalendarSize`, `CalendarStyle` and `CalendarLabels` gain properties (the day height
  cap, the legend tokens, the week actions) and `MonthHeader` an `actions` parameter, all with
  defaults. Calls compile unchanged; code compiled against an earlier version must be rebuilt.
- `datetime`: `CalendarSize.Compact` caps a day at 40dp tall, so a compact calendar wider than about
  300dp has shorter rows than before.

### Removed

- `foundation`: `AdaptiveSheet` and `AdaptiveDefaults.usesDialog`, without deprecation; see
  Migrating.
- `datetime`: the month and year wheels inside `Calendar`, replaced by the month and year levels.
  This release removes, without deprecation:
  - `CalendarState.isMonthPickerExpanded`, `expandMonthPicker()`, `collapseMonthPicker()`,
    `toggleMonthPicker()` — use `level`, `zoomOut()` and `showDays()`;
  - `CalendarScope.isMonthPickerExpanded`, `toggleMonthPicker()`, `collapseMonthPicker()` — use
    `level`, `zoomOut()` and `showDays()`;
  - `MonthHeader(showMonthPicker = …)` — now `zoomable`;
  - `CalendarSize.monthPicker` and `CalendarStyle.monthPicker`; `monthPickerToggle` on both is now
    `levelToggle`. `MonthYearPicker` takes its size from `LocalWheelPickerSize`;
  - `CalendarLabels.monthPickerAction`, `monthPickerExpanded`, `monthPickerCollapsed` — use
    `chooseMonthAction`, plus the new `chooseYearAction`, `pickMonthHint`, `pickYearHint`,
    `yearSpan`, `previousYearAction`, `nextYearAction`, `previousYearsAction`, `nextYearsAction`.
  - An app that wants wheels places `MonthYearPicker` in its own sheet with Cancel and Done.

### Migrating

- `AdaptiveSheet(visible, onDismissRequest, header = …, footer = …) { … }` becomes a `FlowModal`
  driven from the same state, or a `Dialog` where the app wants a centred window:

  ```kotlin
  val sheet = rememberFlowModal()
  LaunchedEffect(visible) { if (visible) sheet.show(partial = false) else sheet.hide() }
  FlowModal(controller = sheet, onDismissRequest = onDismissRequest, header = …, footer = …) { … }
  ```

- `AdaptiveDefaults.usesDialog(window)` has no replacement: choose the sheet or the dialog where it
  opens. An app that wants its own rule reads `ArecaTheme.hostWindow`.
- `FlowModalSize.default(maxWidth = AdaptiveDefaults.ReadableWidth)` is the default now; drop it.
  A sheet that should span a wide window passes `maxWidth = Dp.Unspecified`.
- An app that wants its menus as sheets provides `LocalAdaptiveMenuPresentation provides
  AdaptiveMenuPresentation.Sheet` in `componentDefaults`.
