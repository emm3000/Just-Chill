---
paths:
  - "core/ui/src/main/kotlin/**"
  - "androidApp/src/main/kotlin/**"
  - "feature/*/src/main/kotlin/**"
---

# Shared UI rules

These rules state ADR 028's look, Noche. Where a screen still differs the code wins, per CLAUDE.md's final rule, and a ticket that is not about its look keeps what it finds.

The design system lives in `:core:ui`: the atoms under `core/ui/atoms/` (`com.emm.justchill.core.ui.atoms`) and the tokens under `core/ui/theme/` (`com.emm.justchill.core.ui.theme`). The navigation vocabulary is `:core:ui`'s `core/ui/navigation/` (`AppRoute` and its markers, `AppNavigator`, `NavHostBindings`, the `PlatformHostActions` interface), and the shared sheets sit in `core/ui/sheets/`. The app shell is `:androidApp`'s `shell/` (the nav host, the shortcut routes, the SAF host actions), not a feature package.

## The iron rule

Feature screens call **only** the repo's atoms. **Never** a raw Material3 control — no `Button`, `TextField`, `OutlinedTextField`, `Card`, `Chip`, `Switch`, `IconButton`, `Snackbar`, `TopAppBar`. There is an atom for each job: a filled, a neutral and a text button, a field, a chip, a two-way control, an icon button (`HeaderButton`), a row (`ListRow`) and a notice (`NavHostBindings.showMessage`). A yes or no is a two-way control or a sheet, so there is no switch.

`Text` and `Icon` have no atom; they are allowed only with a `LocalEmmType` role and a `LocalEmmColors` token, never an inline `TextStyle` or a literal color. A sheet is an `EmmSheet`, the only caller of `ModalBottomSheet`: it brings the ground, the handle and the padding for the keyboard and the navigation bars.

A custom component written inside a screen never replaces an atom that exists for that purpose. If the atom does not fit, extend or modify it first.

## Before creating a component

1. **Check `core/ui/atoms/` first.** If it exists, use it. No exceptions.
2. **Decide the scope.** Used by a single screen, it belongs to its own `:feature:<name>` package, as a sibling file or under `components/`. Used app-wide, it belongs in `:core:ui`'s `core/ui/atoms/`.
3. **If it must be created**, template on `IconBtn.kt` (the 48dp target around a smaller glyph) or `PillButton.kt` (a button that waits), name it by its role with a matching file name, and include a `@PreviewAtom`, which draws font scale 1 and 2, wrapped in `EmmTheme`.

## Theme tokens are the style guide

`EmmColors.kt`, `EmmType.kt`, `EmmSpacing.kt` and `EmmRadii.kt` hold every value, reached through `LocalEmmColors`, `LocalEmmType`, `LocalEmmSpacing` and `LocalEmmRadii`. There is no document holding hex codes or dp, and none should be created: a second copy drifts. This section says which token to reach for and why; the value is in the file.

`EmmColorsContrastTest` holds the contrast of both palettes. Nothing else is enforced mechanically: the gate sees Kotlin, not dp, and goes green on a 14dp tap target. Conformance is verified on `justchill-api36`, in Oscuro and in Claro, chosen in Ajustes; with Como el teléfono chosen, `adb -s <serial> shell cmd uimode night yes|no` switches it. A deliberate exception gets a name that states its constraint, or a line in the module's `CLAUDE.md` when a name cannot hold it; a screen that needs a new value adds a token, never a literal.

### Principles

1. **The answer leads.** A screen opens with the amount or the sentence that answers its question, and what explains it goes below. One hero per screen; every amount carries tabular figures.
2. **One thing to do.** One button filled with `accent` per screen, and where there is a bar it is Anotar. On the pad the chips do the saving, so it has none.
3. **Plain words.** Copy says what happened and what to do next, addressing the reader as tú, in words they would use: "Te pasaste S/ 86.40", "No pudimos leer tus movimientos". A button names what it does ("Borrar categoría"), never "Aceptar".
4. **A failure is never a zero.** A read that failed shows the failure, what is still safe and Reintentar where the figure would be. A write that failed keeps everything typed and says so beside the control to press again, never on top of it.
5. **Undo before asking.** What can be brought back is deleted at once, with Deshacer. A sheet asks only about what cannot, and says what will be lost with its figures (ADR 028 Decision 11).
6. **Positive is tinted; negative stays neutral.** An income amount takes `success` and `+`; an expense stays `textPrimary`, never red: `danger` means broken or about to be deleted, not "money leaving". A signed net follows the same rule, and a magnitude under its own label ("Te deben", "Gastaste") keeps no sign. A net routes its sign and tint through `Money.positiveMoneyFormatted()` (`:core:presentation`) and `AmountTone.color()` (`:core:ui`'s `core/ui/atoms/AmountTone.kt`); an inline `if` there reopens the untinted-positive bug.

### Colour

- **Two palettes, one set of names.** `EmmColors.kt` holds dark and light; Ajustes picks one, dark at the first open. Code names a token, never a theme: an `if (dark)` outside `core/ui/theme/` is a bug. The window background in Android resources repeats `bg`, because it paints before the first frame.
- **Each hue means one thing**, the table in ADR 028 Decision 6, and a word, a sign or an icon always says it too.
- **Ground** (`bg`, `surface1`, `surface2`, `border`, `borderFocus`): `bg` is the ground of every screen and every sheet. `surface1` is what can be pressed or one thing said apart: a chip, a tile, the bar, an offer. A list never sits on one. `surface2` is the neutral button and the track of a share bar. `borderFocus` is what has to be seen without being read: the outline of a field and of the "Más" chip, the line of the month before, the bars of other months. `scrim` covers the page behind a sheet, and its alpha dims the page behind a dialog.
- **Text**: `textPrimary` for what is read first, `textSecondary` for what explains it.
- **Accent**: `accent` is only ever a fill: under `onAccent` on the main button and on Anotar, and inside a 2dp `accentInk` edge on this month's bar. What is drawn or written in the accent has tokens of its own: `accentInk` for the month line, with `accentArea` under it, and `typedInk` on `typedGround` for the amount being typed. Lime cannot be read on a light ground, so there Claro writes in ink and puts the lime under it; the edge is that ink, and in Oscuro it is lime and nobody sees it. The dotted limit is `textSecondary`, because it crosses that area.
- **Chosen** is a `textPrimary` ground with `bg` on it: a segment, a month, a day, a filter, the type of an account. A category's colour or drawing shows its hue and takes a `textPrimary` ring, and an option in a sheet carries a check.
- **Status**: `success` is money that came in, `warning` something to look at, `danger` something that failed or will be deleted. A notice block sits on the ground of its own status, and there is at most one per screen.
- **Category**: a ground and an ink per hue, on its tile and its bar, never on text. The domain stores a colour *name*; `:core:ui`'s `CategoryResolve.kt` holds the one map from it to a hue, so the palette retunes without a migration. The colour picker offers `selectableColorIds`, one id per hue, and never one the tile cannot render.

### Typography

- Two families, bundled: Gabarito for amounts, titles and buttons, Figtree for the rest. Pick a role by intent: `amountTyped` for the amount being typed, `amountHero` for the answer of a page, `amountM` in rows and for the pair under the answer, `amountS` for the total of a day or a section; `headlineHero` for the sentence of the first page and nowhere else; `headlineL` for a page's question or an empty state, `headlineM` for a sheet's title, `titleL` for the header of a page, `titleM` for a row's title, `bodyL` (default) for running text, `bodyM` for a row's second line, `action` for a button, `labelL` for chips, segments and the names of sections, `labelM` for a chart's labels and the name under an icon, `caption` for the bar and an axis.
- Number formatting is owned by `:core:presentation`'s `NumberFormatEs.kt` and `CurrencyFormat.kt` and pinned by their golden tests: comma thousands, dot decimals (es-PE, hardcoded), `S/` before the number with one space, the sign before the symbol (`+S/ 1,234.56`), the Unicode minus `−` never the hyphen, two decimals always. Five exceptions: an amount being typed shows the digits as typed (`S/ 18`, `S/ 1,250.5`); the monthly limit is whole soles; a chart's label is whole soles without `S/` (`1,158`), from `NumberFormatEs.integerRounded`; a day of a calendar, too narrow for that, shows `compactSoles()` (`1.2k`, and `<1` under one sol); and an end of Buscar's amount chip shows its decimals only when it has some (`S/ 10 a S/ 50`, `Desde S/ 10.50`). The chart and the calendar round, so TalkBack gets the exact amount.
- A hero amount stays on one line and shrinks to fit. A label wraps before it is cut, to two lines on a chip.
- Forbidden: all caps; text sized in `dp`; text under 12sp; italics; mixed alignment inside one vertical column.

### Spacing, shape, icons

- Base unit 4dp: `EmmSpacing` `s0`…`s16`, plus `hairline`, the one sub-unit value. Screen horizontal padding `s5`; `s6` between sections of distinct purpose. Space and ground separate things; a hairline is for a sheet's edge and the bar's.
- Touch targets are 48×48dp, non-negotiable, and 56dp or more for the bar, a main button and a key, which goes down to 48dp in a short window. A child of a fixed-height row is not 48dp by inheritance: `Alignment.CenterVertically` measures at intrinsic height, so a clickable inside a 48dp band carries `fillMaxHeight()` itself. A 48dp header target keeps its glyph on the rows' column by giving the padding back at the edge, never by shrinking the target; the giveback is `EmmSpacing.edgeGiveback(artwork)` in `core/ui/theme/EdgeGiveback.kt`, never a per-module copy of `(s12 - artwork) / 2`.
- `EmmRadii` holds the radii that more than one atom shares: `rFull` for what has a fixed size, an icon button, a person's tile, and for the bar; `rLTop` for a sheet's top; `rTile` for a tile and `rBlock` for a block. A container that can grow with its text, a button, a chip, a field, a notice, takes a fixed corner, half its own least height, written beside that height in its atom and never `rFull`: at a large font that curve would cut the text. No shadows: the scrim is what lifts a sheet.
- `Icons.Rounded.*`; in the bar, the places that are not the current one take `Icons.Outlined.*`. 24dp standard, 20dp inline with body text. An icon is `textPrimary` or `textSecondary`, except a category's and a status's. Never a bank's or a wallet's logo or colours.

### Component invariants

- **The bar** has three places and Anotar. It floats over the content, which fades under it, and the last row scrolls clear of it. The names are always drawn; at a font size where both do not fit, the icon goes. No badge, no count.
- **A row** is a tile, a title, a second line in `textSecondary` and its end. One that opens a page, or a sheet to choose from, ends with its amount, or with `ChevronTrailing` when it has none, never both. One that acts or asks at once has no chevron, and neither has one that only tells, which is not a button. An option in a sheet ends with its check. A row that ends in controls, a chip or an icon, has no chevron and is not pressed itself: each control is a stop of its own for TalkBack and names its row, "Quitar a Luis". The amount of an edit page is pressed as a whole line and ends with `ChevronTrailing`, in the column of its rows. A row grows with the font and never cuts an amount. A transaction row's title is what the user wrote; with nothing written the category takes its place, never a placeholder and never twice. `TransactionUi` in `:core:presentation` derives which one leads.
- **Categories to choose from** come in the pad's order (`GetCategoryOrderUseCase`) wherever they are offered, and with no count.
- **A chip that saves** says it to TalkBack before the press, with the amount and the category. Nothing on the pad moves, reorders or appears between two presses.
- **The keypad never leaves the window.** On a short one the hero shrinks and the chips lose rows, from five to three; at a font size where even that does not fit, the chips scroll and the keys stay.
- **A field** is an outline in `borderFocus` with its name above; on error the outline and the reason under it are `danger`.
- **Buttons.** The main one is `accent`. It takes a `textPrimary` ground instead where the bar already holds the accent, and where all it does is close a sheet. The neutral one is a `surface2` ground, for what can be done and is not the main thing. Two side by side go one under the other when a label does not fit. A button filled with `danger` exists only inside the sheet that asks; outside it the action is `danger` text. What deletes at once, with Deshacer, is in the page's header, where no sheet has a control: a second tap on "Listo" never deletes.
- **A sheet** measures its title, its field and its actions first, and its list takes what is left with `weight(1f, fill = false)`. A list with a height of its own leaves the action under it with none once the keyboard opens.
- **A notice** tells what was done, above the bar, on a `textPrimary` ground. With Deshacer it follows ADR 028 Decision 4, one at a time. A message with nothing to press never takes its place: it is drawn above it, so Deshacer stays where it was.
- **A chart** is one sentence for TalkBack, or is read from its rows, and the drawing is hidden. A share bar is its category's ink on a `surface2` track. The bars of a comparison share one scale and carry their figure in writing: this month's is `accent` in its `accentInk` edge, the others are `borderFocus`, a closed month on its own page is `textPrimary`, and what came in is `success`.
- **The calendar** writes what was spent under each day, never a tint. A `surface1` ground means the day can be opened: it has something noted, whatever its date. A day with nothing is a number in `textSecondary` and is not a button.
- **An empty state** is the mark in `surface2`, what will be there and the action that fills it, which on a tab can be the bar's Anotar.
- No screen shows an account "balance": accounts have no opening balance, so what a screen may say is what was spent with one in a month.
- A screen never applies window insets itself: `AppNavHost`'s `Scaffold` owns them and hands them down as `PaddingValues`. A sheet is a window of its own, and `EmmSheet` pads it.

### Interactive states

- **The press is acknowledged at finger-down**, from the same `MutableInteractionSource` the `clickable` takes: a shaped control — chip, tile, key, button — draws `ripple()` clipped to its shape (`:core:ui`'s `core/ui/atoms/IconBtn.kt`); a full-width row on `bg` swaps its ground to `surface1` through `collectIsPressedAsState()` (`:core:ui`'s `core/ui/atoms/ListRow.kt`). `indication = null` only where that same source is read in the same composable.
- **The chevron is a drawing**: `ChevronTrailing` (`core/ui/atoms/ChevronTrailing.kt`) fixes its size and tint and is hidden from TalkBack. Never `onClickLabel` as the only hint that a row opens something: it reaches TalkBack and nobody else.
- **A disabled or loading control keeps its `clickable`** with `enabled = false` and `role = Role.Button`, so a screen reader still announces a disabled button; `core/ui/atoms/PillButton.kt` shows that mechanism. It never leaves layout (`core/ui/atoms/IconBtn.kt`). It sits on `surface2` with its label in `textSecondary`; a text button has no ground, enabled or not, and only its label steps down. Never `.then(if (enabled) Modifier.clickable(...) else Modifier)`, never a control hidden because it is disabled. A chip on a pad with no amount is not disabled: pressed, it says what is missing.
- **A touch box larger than its artwork** takes `clickable(interactionSource, indication = null)`; the painted child takes `.clip(shape)` then `.indication(interactionSource, ripple())` before its padding (`:core:ui`'s `core/ui/sheets/DayCell.kt`). The order is load-bearing: `clip` before `indication` or the ripple squares, `indication` before `padding` or the label sits outside it. `ripple(bounded = false)` is never used.

### Accessibility floor

Contrast ≥ 4.5:1 for text, ≥ 3:1 for large text and for an outline, a stroke or a bar that carries meaning, in both themes and on every ground it is drawn on, no token grandfathered. A fill needs none against the page when the word on it clears 4.5:1: the word is what is read, as on the lime button in Claro. Every screen holds at 360x640dp and font scale 1.3 with nothing cut. Every interactive element carries a `contentDescription` or `Modifier.semantics`; a decorative graphic is explicitly hidden. `+` and `−` are always paired with words TalkBack can read. Font scale and `ANIMATOR_DURATION_SCALE` are respected.

## Never

- A raw Material3 control in a feature screen.
- A literal color, `.sp` size or `.dp` padding outside `:core:ui`'s `core/ui/theme/`.
- A second lime button on a screen, a colour used for looks, or a status token for a transaction type.
- A figure the app cannot know: a balance, a projection, an average of a month with one day.
- A drawing other than the mark, or emoji as an icon: icons are vector assets or drawn paths.
- A `clickable` whose `MutableInteractionSource` nobody reads.
