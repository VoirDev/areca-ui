---
name: areca-design
description: Design decisions for the Areca UI design system itself — whether a need is met by an existing component, a style, a preset, a new component or a new token, when a picture is agreed before code, the states and themes a component is drawn in, how it is matched to its neighbours, and how a released look changes. Use when proposing, designing, prototyping or reviewing a component, variant, preset, token or visual change in this repository, or when judging a request for a new component.
---

# Designing Areca

This skill decides **whether** something belongs in Areca and **how it looks**. Apply
`areca-component` for the code and `areca-docs` for the docs that go with it. How apps use Areca is
`areca-ui-v1`; its rules about component choice hold for the design of new parts too.

## Reuse before you add

Take the first step that meets the need:

| Step | Example |
| --- | --- |
| 1. A component as it is | A label for an order's state is a `Badge` |
| 2. Its `style`, `size` or a slot | A red card is a `CardStyle` with another colour, not a `DangerCard` |
| 3. A recipe in `docs/recipes/` or the playground | A pricing card is a `Card` with text and a `Button` |
| 4. A new preset or parameter on an existing component | A look several apps would otherwise copy |
| 5. A new component | See the three conditions below |
| 6. A new token | A decision many components share and no token carries |

Search by what the thing is, not by the name you would give it: read
[docs/components.md](../../../docs/components.md), then the playground page of each candidate.

**Why.** Each public name is learned by every user and supported for years. A step skipped is a
second way to draw the same thing.

## A new component meets three conditions

1. **It has no business meaning.** `ReorderableColumn` belongs here; a payment row belongs to an app.
2. **It cannot be assembled** from existing components through `style`, `size` and slots. If it can,
   it is a recipe.
3. **Two different uses are described in the issue.** `StarRating`: a product review and a rating of
   a trip.

Meeting them makes a proposal worth discussing; a maintainer decides. When one fails, say which one
and offer the recipe or the style that covers the need.

A part of a whole screen (sign-in, profile, attachments) belongs to a flow module and follows
[flow/FLOWS.md](../../../flow/FLOWS.md) instead.

## Agree on the picture first

| Change | Before code | In the pull request |
| --- | --- | --- |
| New component, or a visible change to an existing look | A picture in the issue, agreed with a maintainer | Renders of the result, light and dark |
| New preset, a fix to spacing, colour or alignment | Nothing | Renders before and after |

The picture can come from anything: HTML, Figma, a sketch. It shows the main states, both themes and
real text, and names the existing tokens it uses.

The issue keeps the picture as a record. Once merged, **the playground page is the reference** for
how the component looks. Do not commit mock-ups or a `design/` directory.

Design plugins such as `frontend-design` help to explore a direction. Areca's tokens, component
model and these rules win over their advice: a new direction never brings its own palette, font,
radius or shadow.

## One visual language

The values and their meaning are in [docs/theme.md](../../../docs/theme.md) and
[docs/customising.md](../../../docs/customising.md). What a design must respect:

- **Colour by role.** A fill, track or hairline reads `ArecaTheme.surface` (`raised`, `well`,
  `separator`, …), so it is right on a grey page, in a white card and in a sheet. A fixed `bg…`
  colour is for a tone that means something.
- **Meaning and loudness are separate.** `ActionColor` says what an action means; `solid`, `soft`,
  `outlined` and `plain` say how loud it is. Never add a preset that mixes them.
- **Tokens before numbers.** Spacing, type, radius, elevation and motion come from the theme. A
  metric of the component's own (a track's height) is a field of its `XSize`, never a number inside
  the drawing code.
- **Heights line up.** Controls that sit in one row take their heights from `ArecaTheme.sizing`.
- **Quiet by default.** The `Default` is the calmest look that works; louder looks are chosen.

```kotlin
// Wrong: right on a white page only
Modifier.background(Color(0xFFF2F2F5), RoundedCornerShape(12.dp))

// Right: a well of whatever surface it is drawn on
Modifier.background(ArecaTheme.surface.well, ArecaTheme.shapes.lg)
```

### A new token

Add one only when a decision repeats across components and no existing token says it. Name it by its
role (`band`), not its value (`gray20`). It needs a value for light and dark, for both
`SurfaceLayout`s when it is a surface role, and a picture agreed first: a token reaches every app.

## Match the neighbours

Before proposing a look, pick the two or three closest components and render them beside the new one,
in the same theme and on the same surface. Compare height, padding, gap, radius, type role, icon
size, and press and focus feedback. Every difference has a reason you can say in one sentence;
otherwise remove it.

*Example:* a new chip-like control is compared with `Chip`, `Badge` and a small `Button`.

## Draw every state

A design is complete when each of these is drawn or ruled out:

- **Interaction:** default, hover, pressed, keyboard focus, disabled; selected where it applies.
- **Content:** loading, empty and error where it applies; long text, no text, missing optional slots.
- **Theme:** light and dark; on the page, in a card and in a sheet.
- **Input:** touch and pointer sizes.
- **Reader:** right to left, and a large font scale without clipped text.

## Accessibility is part of the design

- Text has a contrast of at least 4.5:1, and icons and control outlines that carry meaning 3:1. Use
  the foreground tokens made for it; `fgMuted` never carries meaning alone.
- Colour is never the only sign: an error also has words or an icon.
- A pressable control has a 48dp target under touch, even when it draws smaller.
- Focus is a visible ring outside the shape. Nothing clips it.
- Motion explains a change, and the component still works without it.
- The design says what a screen reader announces: the role, the name, the state, and the action that
  replaces a gesture such as a drag.

What components do today: [docs/accessibility.md](../../../docs/accessibility.md).

## Changing a released look

A changed `Default` or token restyles every app that updates, with no change to its code.

| Change | How it ships |
| --- | --- |
| Fix: contrast, clipped text, broken alignment | Change `Default`; `Fixed` in the changelog; any release |
| New look | A new preset; `Default` stays; `Added` in the changelog |
| Another `Default` or token value | Picture agreed first; a minor release or later; `Changed`, and `Migrating` says how to keep the old look |

*Example:* rounder buttons. `Migrating` names the `shape` to pass to keep the previous corners.

When it is unclear whether a change is a fix or a new look, ask a maintainer with both renders.

## Checklist

- [ ] The first sufficient step of "Reuse before you add" was taken, and the issue says why earlier
      ones do not work.
- [ ] A new component meets all three conditions.
- [ ] The picture was agreed in the issue, where the change needs one.
- [ ] Fills and hairlines read surface roles; no literal colours; own metrics are in `XSize`.
- [ ] It was rendered beside its closest neighbours, and each difference has a reason.
- [ ] Every state, both themes, touch and pointer, right to left and long text were checked.
- [ ] Contrast, touch target, focus ring and the spoken text are settled.
- [ ] A changed `Default` or token has its changelog entry and a way back.
