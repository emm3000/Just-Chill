---
status: superseded by 028
date: 2026-12-27
---
# The app is a page, in light and dark

Supersedes ADR 017, except where Decision 8 keeps it. Amends ADRs 021 and 022.

ADR 017 answered "se siente hecho con IA, sin identidad" with black, monochrome
and flat. Three months of daily use later the owner asked to change the design
completely, "tal como Notion". The model fits what the app holds: a Month is a
page, its totals are properties of that page, and its Transactions are rows with
a coloured tag. The owner chose it over three alternatives drawn on the same
canvas, https://claude.ai/artifact/DqNAh1zAb3x3n77UAY3a4b, and asked for both
themes. The canvas is an input, not a deliverable.

The idea is borrowed; the look is this app's own. No colour value, icon or
illustration comes from Notion.

## Decision

1. **Light and dark, following the phone.** No switch inside the app. Both
   palettes live in `EmmColors.kt`. Two values are written elsewhere, each for a
   reason: the window background in Android resources, which paints before the
   first frame, and the cover's own colours, in the file that draws it. Light
   sits on white, dark on a warm near-black.
2. **The month is a page.** Movimientos opens with a drawn cover, the page icon,
   the Month as its title and three properties: Gastado, Entró, Neto. The title
   opens the month picker. The cover is one vector scene that ships with the
   app, by day in light and by night in dark; it scrolls away with the page.
3. **A category is a tag, and a Transaction is one line.** The category's name
   sits on a tinted ground in the hue it already stores, and the tag replaces the
   8dp dot everywhere. A row reads note, tag, amount. Without a note the tag
   takes the note's place, so nothing is written twice. The
   category's icon, the account and the hour leave the row: the icon stays in the
   category's own screens, the account is on the movement when it opens, the hour is
   stored and no longer drawn. The stored
   colour names already map to six hues, so no stored value changes.
4. **One accent, two uses.** `accent` paints the page icon and the current month
   in a chart. A callout, one tinted block with an icon and a sentence, is the
   only filled container: terracotta on Reporte, slate everywhere else. The tile
   that opens a Person's or a Loan's page is slate, because neither stores a
   colour.
5. **One family.** Inter carries amounts too, with tabular figures. IBM Plex
   Mono leaves the app. Section headers are written in sentence case; the
   tracked capitals of `Eyebrow` go.
6. **Editing is filling properties.** The pad and every form show the amount,
   the note, then one row per property: Tipo, Categoría, Cuenta, Fecha. Tipo
   switches in place with one tap. The keypad of ADR 021 stays. With the
   keyboard closed the amount, the keypad and the button are always on screen;
   the note and the rows between them scroll. A window about 680dp tall, system bars
   excluded, shows everything at once. On
   360x640dp with a three-button bar (568dp left) the fixed parts take 369dp and
   the amount about 44dp, so the note, Tipo and Categoría are in view and Cuenta
   and Fecha are one swipe away. Nothing measures the window.
7. **Views come last.** Lista, Categorías and Días over the same Month. The strip
   that switches them ships with the second view, never before: a strip with one
   item says nothing.
8. **What stays.** From ADR 017: no cards, no shadows, `success` as the only
   colour money wears, an expense never red, the month's spend named first. From
   ADR 021: the silent preselection from the top Frequent combo, one layout for
   add and edit, the hero that gives way first on short windows. From ADR 022:
   Movimientos as home, the five-slot bar, the pad as a pushed screen.

Execution is waves over trunk, each a reviewed pull request that leaves the app
usable on the owner's phone: tokens, then shared atoms, then Movimientos, the
pad, Reporte, the remaining screens, and the views. Between waves the app mixes
both looks. That is accepted; a long branch is not.

## Consequences

- `.claude/rules/ui-components.md` is rewritten here to the target. Until a
  screen's wave lands, the code wins, by CLAUDE.md's final rule.
- Every screen is checked twice, once per theme, and so is the capture pad's
  screenshot matrix.
- The contrast floor holds in both palettes. A host test measures it, so a
  retuned value that fails the floor fails the gate.
- Capture stays under fifteen seconds and takes no more taps than before: the
  pad's defaults and the one-tap type switch are what protect that, and the
  pad's ticket counts the taps.
- No table, migration or snapshot section changes. The owner's data is not
  touched.
- `FrequentComboChip`, `CategoryDot`, `Eyebrow` and the legacy `components/` are
  removed as their last caller moves.

## Considered options

- **Light only**, as first drawn. Half the checking, and a white screen at night
  in an app its owner uses at night.
- **A theme switch in Más.** A setting for one person who already set the phone.
- **Cuaderno**, a squared notebook with handwriting. The most distinct of the
  four, and handwriting tires in a long list.
- **Mosaico**, blocks sized by spend. It shows where money goes without reading,
  and breaks down at the owner's 23 categories.
- **En palabras**, the month told in sentences. It makes amounts hard to compare
  and needs a phrase parser.
- **Account and hour under the note**, as today's row has them. It keeps two
  facts in view and doubles the height of every row; the owner chose the canvas
  with one line.
- **Pairs of properties on short windows**, so the pad never scrolls. It is the
  second arrangement ADR 021 removed, and pairs clip at a large font.
- **A cover the owner can change**, as Notion allows. It adds storage, a picker
  and a snapshot section for decoration.
