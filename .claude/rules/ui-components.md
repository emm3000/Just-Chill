---
paths:
  - "core/ui/src/main/kotlin/**"
  - "androidApp/src/main/kotlin/**"
  - "feature/*/src/main/kotlin/**"
---

# Shared UI rules

These rules state ADR 026's target: a page, in light and dark. It lands in waves, and until a screen's wave lands the code wins, per CLAUDE.md's final rule. A ticket that moves no screen to the new look keeps the look it finds.

The design system lives in `:core:ui`: the atoms under `core/ui/atoms/` (`com.emm.justchill.core.ui.atoms`) and the tokens under `core/ui/theme/` (`com.emm.justchill.core.ui.theme`). `core/ui/components/` holds legacy `Emm*` widgets that are **not** the design system. The navigation vocabulary is `:core:ui`'s `core/ui/navigation/` (`AppRoute` and its markers, `AppNavigator`, `NavHostBindings`, the `PlatformHostActions` interface), `AmountInputSheet` sits in `core/ui/sheets/` and `FormSection` is an atom. The app shell is `:androidApp`'s `shell/` (the nav host, the shortcut routes, the SAF host actions), not a feature package.

## The iron rule

Feature screens call **only** the repo's atoms. **Never** a raw Material3 control — no `Button`, `TextField`, `OutlinedTextField`, `Card`, `IconButton`, `Snackbar`, `TopAppBar`. The atoms for those are `FilledCta` / `OutlinedCta` / `StickyCTA`, `UnderlineTextField`, `IconBtn`, `showEmmSnackbar`, `JcTopBar`.

`Switch` has no atom: it is allowed only with `colors = emmSwitchColors(...)` from `:core:ui`'s `core/ui/atoms/EmmSwitch.kt`, never Material's default colours. `Text` and `Icon` have no atom; they are allowed only with a `LocalEmmType` role and a `LocalEmmColors` token, never an inline `TextStyle` or a literal color. `ModalBottomSheet` is the one Material3 container in use, always with `SheetDragHandle`.

A custom component written inside a screen never replaces an atom that exists for that purpose. If the atom does not fit, extend or modify it first.

## Before creating a component

1. **Check `core/ui/atoms/` first.** If it exists, use it. No exceptions.
2. **Decide the scope.** Used by a single screen, it belongs to its own `:feature:<name>` package, as a sibling file or under `components/`. Used app-wide, it belongs in `:core:ui`'s `core/ui/atoms/`.
3. **If it must be created**, template on `IconBtn.kt` (the 48dp target around a smaller glyph) or `FilledCta.kt`, name it by its role with a matching file name, and include a `@Preview` wrapped in `EmmTheme`.

## Theme tokens are the style guide

`EmmColors.kt`, `EmmType.kt`, `EmmSpacing.kt` and `EmmRadii.kt` hold every value, reached through `LocalEmmColors`, `LocalEmmType`, `LocalEmmSpacing` and `LocalEmmRadii`. There is no document holding hex codes or dp, and none should be created: a second copy drifts. This section says which token to reach for and why; the value is in the file.

Nothing enforces these rules mechanically: the gate sees Kotlin, not dp, and goes green on a 14dp tap target. Conformance is verified on `justchill-api36`, in light and in dark (`adb -s <serial> shell cmd uimode night yes|no`). A deliberate exception gets a name that states its constraint, or a line in the module's `CLAUDE.md` when a name cannot hold it; a screen that needs a new value adds a token, never a literal.

### Principles

1. **The page leads, then the numbers.** A screen opens with its title in `headlineL`; a Month, a Person or a Loan is a page, and its totals are properties under the title. The capture pad is the one screen led by a number: its amount is the **one** hero, up to 64sp. Every amount carries tabular figures.
2. **Negative space is a component.** Whitespace has a name (`EmmSpacing`), a size and a reason. Crowding is a design failure.
3. **Hierarchy through type and tone, never through hue.** Emphasis is a step down the text ladder (`textPrimary` → `textSecondary` → `textTertiary`) or a change of size and weight. Hue appears in seven places and nowhere else: `success`, the status tokens, the category tag, a callout (`terracotta` on Reporte, `slate` elsewhere), the tile that opens a person's or a loan's page (`slate`), `accent`, and the cover drawing.
4. **Positive is tinted; negative stays neutral.** An income amount takes `success`; an expense stays `textPrimary`, never red. `danger` means destructive or broken, not "money leaving". A signed net or balance aggregate (a month net, a total owed) follows the same rule: positive takes `+` and `success`, zero or negative stays neutral. A magnitude under its own label ("Por cobrar", "Entran") is not a net and keeps the unsigned income/expense semantics. A new net or balance routes its sign and tint through `Money.positiveMoneyFormatted()` (`:core:presentation`) and `AmountTone.color()` (`:core:ui`'s `core/ui/atoms/AmountTone.kt`); an inline `if` there reopens the untinted-positive bug.
5. **Hairline over surface.** Rows sit on `bg` and separate with space or a `border` hairline at `spacing.hairline`, never by being lifted onto a lighter ground. No card, no elevation shadow. The one filled container is a callout: an icon and one sentence on a tag ground, at most one per screen. It states something and carries no action; an action is a row or a button under it.

### Colour

- **Two palettes, one set of names.** `EmmColors.kt` holds light and dark; the phone's setting picks one, with no switch in the app. Code names a token, never a theme: an `if (dark)` outside `core/ui/theme/` is a bug. The cover drawing is the one exception: it picks its scene by theme and holds its own colours. The window background in Android resources repeats `bg`, because it paints before the first frame.
- **Surface** (`bg`, `surface1`…`surface3`, `border`, `borderFocus`): `bg` is the ground of every screen and every sheet. The steps above it are for a pressed row, a keypad key, a selected segment, small tiles and a chart's other bars, never for containing content.
- **Text** (`textPrimary`, `textSecondary`, `textTertiary`, `textDisabled`): the ladder is the whole hierarchy. A screen's primary button is filled with `textPrimary` and labels itself in `bg`, so it inverts with the theme.
- **Colour is a datum, never a style.** A hue says something the data said: `success` for money in, a status token for a system state, a tag for a category. The callout and the person's or loan's tile have a fixed hue, given under Principles. `accent` is the one brand hue and has two uses: the page icon and the current month in a chart.
- **Status** (`success`, `warning`, `danger`, `info`): system state, plus `success` for income. The readable mark is always the full-strength token.
- **Category** is a tag: its name in the hue's `ink` on the hue's `ground`, never a dot and never an icon tint. Six hues, `graphite` the fallback. The domain stores a colour *name*; `:core:ui`'s `CategoryResolve.kt` holds the one map from it to a hue, so the palette retunes without a migration. The colour picker offers `selectableColorIds`, one id per hue, and never one the tag cannot render.

### Typography

- One family, Inter, bundled. Amounts add `tnum` through the `amount*` roles. Pick a role by intent: `amountHero` for the pad's number, `amountM` / `amountS` in rows and properties; `headlineL` for the page title and nothing else, `headlineM` for a dialog's or an empty state's title, `titleL` / `titleM` for section headers, `bodyL` (default) / `bodyM` for running text, `labelL` / `labelM` for buttons, tags and chips, `caption` for metadata.
- Number formatting is owned by `:core:presentation`'s `NumberFormatEs.kt` and `CurrencyFormat.kt` and pinned by their golden tests: comma thousands, dot decimals (es-PE, hardcoded), `S/` before the number with one space, the sign before the symbol (`+S/ 1,234.56`), the Unicode minus `−` never the hyphen, two decimals always. In a hero amount the prefix and decimals are deemphasised so the integer part carries the glance.
- Italics are reserved for a secondary meta label (the `Variable` marker, a note). Never an amount.
- Forbidden: all caps; text sized in `dp`; more than three weights on one screen; mixed alignment inside one vertical column.

### Spacing, radii, elevation, icons

- Base unit 4dp: `EmmSpacing` `s0`…`s16`, plus `hairline`, the one sub-unit value, for every border, rule and selected ring. Screen horizontal padding `s4`, never less; `s6` between sections of distinct purpose.
- Touch targets are 48×48dp, non-negotiable. A child of a fixed-height row is not 48dp by inheritance: `Alignment.CenterVertically` measures at intrinsic height, so a clickable inside a 48dp band carries `fillMaxHeight()` itself. A 48dp header target keeps its glyph on the rows' column by giving the padding back at the edge, never by shrinking the target; the giveback is `EmmSpacing.edgeGiveback(artwork)` in `core/ui/theme/EdgeGiveback.kt`, never a per-module copy of `(s12 - artwork) / 2`.
- `EmmRadii` holds every radius, `rLTop` for sheet tops, `rFull` for circles. `rXS` for a tag and a chart bar; `rS` for a button, a keypad key, a segment, a field, an `IconBtn`, a callout and any small tile; `rM` for the page icon, a dialog and the snackbar. No shadows: a sheet's container is `bg` with `SheetDragHandle`, and the scrim is what lifts it; `surface1`…`surface3` never fill a sheet or screen container.
- `Icons.Outlined.*`; filled only when the icon represents a state. 24dp standard, 20dp inline with body text, 32dp rare. An icon is `textSecondary` or `textTertiary`, never tinted, with three exceptions: the page icon in `accent`, an icon inside a callout or that tile, which takes that hue's `ink`, and an icon that marks a status or a destructive action, which takes its status token (`success` or `danger` on the snackbar, `danger` on the row menu's "Borrar"). Never a brand logo or a bank's registered colours. The icon and label maps stay in `:feature:account`'s `AccountPalette.kt`.

### Component invariants

- There is no card. Rows sit directly on `bg`; a group is separated by space or a `spacing.hairline` rule and named by a header above it, in sentence case.
- A property row is an icon, a label in `textSecondary` and a value in `textPrimary`, with the values on one column down the screen. On a page it is read; on a form the whole row is a 48dp target that opens its picker, and a property with two values switches in place.
- A text input has no box: `UnderlineTextField`, `border` at rest, `borderFocus` on focus, `danger` on error with the helper text matching. The pad's note is the one input with no line at rest.
- `borderFocus` is the **only** selected or focused boundary, for a pill, chip, tile or day cell as much as for an input underline: a selected control keeps its `spacing.hairline` ring and brightens it, never `textPrimary` (#282). A hand-rolled `if (selected) textPrimary else border` is the bug this rule closes: it is a second high-contrast element beside the CTA. A segment selected by a `surface2` fill draws no ring, and the active view in a strip takes a `textPrimary` underline and nothing else.
- A screen's primary action is one full-width filled button, the only high-contrast element on it beside the bar's add key. A destructive action never takes it: `danger` text and a `danger` hairline on a transparent ground.
- Bars and charts have no track; the bar decorates and the row carries the meaning (`contentDescription` on the row, the graphic hidden from TalkBack).
- A transaction row is one line: what the user wrote, the category tag, the amount. With nothing written the tag takes the title's place; never a placeholder, never the category twice. `TransactionUi` in `:core:presentation` derives which one leads.
- No screen shows an account "balance": accounts have no opening balance, so every per-account figure is a month-scoped net and says so.
- A screen never applies window insets itself: `AppNavHost`'s `Scaffold` owns them and hands them down as `PaddingValues`. `ModalBottomSheet` is its own window and the one exception.

### Interactive states

- **The press is acknowledged at finger-down**, from the same `MutableInteractionSource` the `clickable` takes: a shaped control — pill, chip, tile, circle, button — draws `ripple()` clipped to its shape (`:core:ui`'s `core/ui/atoms/IconBtn.kt`); a full-width row on `bg` swaps its ground to `surface1` through `collectIsPressedAsState()` (`:feature:profile`'s `ProfileRow.kt`, `ProfileRowWithTrailing`, and `:feature:category`'s `CategoriesScreen.kt`) — that swap is what `surface1` is for. `indication = null` only where that same source is read in the same composable. One exemption: `core/ui/atoms/Segmented.kt`'s `SegmentCell`, whose selected fill repaints under the finger.
- **A navigable row ends with `Icons.Outlined.ChevronRight`** at `spacing.s4`, `textTertiary`, `contentDescription = null`, after the amount column when there is one — navigable meaning the tap pushes a screen that holds more rows. A row that opens an editor, a sheet or a dialog carries none, and a navigable row never ends bare. Never `onClickLabel` as the only hint: it reaches TalkBack and nobody else. The canonical glyph is the `ChevronTrailing` atom (`core/ui/atoms/ChevronTrailing.kt`); it fixes the size and the tint, and `enabled = false` switches the tint to `textDisabled`.
- **A disabled or loading control keeps its `clickable`** with `enabled = false` and `role = Role.Button`, so a screen reader still announces a disabled button; `core/ui/atoms/OutlinedCta.kt` and `core/ui/atoms/EmmDialog.kt` show that mechanism. It never leaves layout (`core/ui/atoms/IconBtn.kt`). Its label is `textTertiary`. The two atoms above sit on `bg`, and `EmmButton.kt`'s `surface1` ground goes with the legacy widgets, as do the `textDisabled` labels still on `EmmButton.kt` and `:feature:profile`'s `ProfileRow.kt`. Never `.then(if (enabled) Modifier.clickable(...) else Modifier)`, never `textDisabled` on the label that names the blocked action (that token is for the meta text beside it), never a control hidden because it is disabled.
- **A touch box larger than its artwork** takes `clickable(interactionSource, indication = null)`; the painted child takes `.clip(shape)` then `.indication(interactionSource, ripple())` before its padding (`:core:ui`'s `core/ui/sheets/DatePickerSheet.kt`, `ShortcutPill`; `DayCell` for the clipped ripple alone). The order is load-bearing: `clip` before `indication` or the ripple squares, `indication` before `padding` or the label sits outside it. `ripple(bounded = false)` is never used.

### Accessibility floor

Contrast ≥ 4.5:1 for text, ≥ 3:1 for large text and for `borderFocus`, in both themes, on `bg` and on `surface1`, no token grandfathered; a tag's `ink` is measured on its own `ground`. Every interactive element carries a `contentDescription` or `Modifier.semantics`; a decorative graphic, the cover included, is explicitly hidden. `+` and `−` are always paired with words TalkBack can read. Font scale and `ANIMATOR_DURATION_SCALE` are respected.

## Never

- A raw Material3 control in a feature screen.
- A literal color, `.sp` size or `.dp` padding outside `:core:ui`'s `core/ui/theme/`, the cover drawing's own colours aside.
- A card, an icon tinted outside the cases above, or a colour that is not a datum; a status token never means a transaction type.
- An illustrated mascot in an empty state, or emoji as an icon: icons are vector assets or drawn paths.
- A `clickable` whose `MutableInteractionSource` nobody reads.
