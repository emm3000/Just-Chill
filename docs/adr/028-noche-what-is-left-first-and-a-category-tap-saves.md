---
status: accepted
date: 2026-12-27
---
# Noche: what is left comes first, and a category tap saves

Supersedes ADRs 021 and 026. Amends ADR 022: the list as home and the pushed pad
stay, the five-slot bar goes. The monthly limit is ADR 029 and the debts the reader
owes are ADR 030, because each one changes the schema.

The owner rejected ADR 026's page on the day it was accepted, "feo, sin sentido,
sin experiencia de usuario", and asked for "algo vendible o atractivo para los
usuarios, diseño amigable, intuitivo". Four directions were drawn and the owner
chose Noche: near-black ground, one lime accent, the amount first, the month as a
line, the Category picked in one tap. Every screen and state is on
https://claude.ai/artifact/9MkUXpPwCFQMzYSYj9bHNg, an input and not a deliverable.

## Decision

1. **Inicio answers "how am I doing this month" before anything else.** It takes
   the place of Movimientos: the answer on top, the days below, search and Ajustes
   in the header. With a limit it reads "Te quedan S/ 642.50" and what that gives
   per day; without one, "Gastaste S/ 1,157.50" and the difference with the same
   day of the month before.

2. **The month is a line.** It is the running total of Spends and it ends today
   with a dot. It has one reference at a time and never a projection:

   | State | What it shows |
   |---|---|
   | With a limit | A dotted line at the limit |
   | No limit | The line of the month before, in grey |
   | First movement ever | A dot, "Tu línea empieza aquí", with no comparison and no figure per day |
   | Over the limit | "Te pasaste S/ 86.40", and the line's end in amber |
   | A closed month | A white line and what was spent, never "te quedan" |
   | Could not be read | No line and no zero: the failure and Reintentar |

   TalkBack gets the line as one sentence with the same figures.

3. **A Category tap saves.** Decided by the owner on 2026-12-27. Anotar, the
   digits, the Category: two taps plus the digits, where the old pad took two when
   its guess was right and four when it was not. There is no Guardar button.
   - The pad opens on a Spend, today, with the last Account used.
   - The chips are the Categories used most in the three months before this one,
     then the seed's order, in as many rows as the window holds: five on a common
     phone, three on the smallest. That order holds for the whole Month, so a chip
     never moves under a finger that has learnt its place. The last one is the
     latest Category picked from "Más", so a new one is at hand the next time.
   - "Más" holds a search, every Category, "Nueva" and "Guardar sin categoría".
     What was searched and does not exist can be created from there. A Category
     created from the pad saves the movement in it, and the button says so: "Crear
     y guardar S/ 18.00".
   - The keypad has a decimal point in place of "00", so S/ 18 is two keys.
   - Two rules of ADR 021 stand: the type is chosen in words, with no `±` key, and
     `MainActivity` stays upright.

4. **A wrong tap costs two taps and no typing.**
   - "Guardaste S/ 18.00 en Comida" stays 10 seconds with Deshacer, longer when
     the phone's accessibility setting asks for more time. It outlives a change of
     tab and ends when another movement starts. With TalkBack on it stays until it
     is used, dismissed or replaced, because Android stretches the 10 seconds only
     for someone who changed that setting.
   - Deshacer deletes the movement and reopens Anotar with the Amount, Account,
     date and note as they were: "Ya no está guardado. ¿En qué fue?".
   - TalkBack says what a chip does before it is pressed, "Guardar S/ 18.00 en
     Comida". After the save it reads the message without taking the focus, and
     Deshacer is a button.
   - The first tap wins. The save is marked as running in the same call, so every
     later tap on a chip or a key does nothing until it ends. Two quick taps never
     write two movements.
   - With no Amount, a chip saves nothing and selects nothing: "¿Cuánto fue?"
     turns amber and is read aloud.
   - When the save fails the pad keeps everything typed: "No se guardó. Toca la
     categoría otra vez".
   - Once the message is gone the row opens the movement, and its Category changes
     there. Its type changes by picking a Category of the other type.

5. **Three places with names, and one action.** The bar holds Inicio, Resumen,
   Deudas and a lime Anotar. Google's study of its expressive design found that
   removing labels "resulted in decreased usability", so the names stay at every
   font size and the icon is what gives way. Cuentas leaves the bar: a month's Net
   per Account reads like a balance, and the app cannot know a balance. What was
   spent with each Account is in Resumen, "Con qué pagaste"; the list to edit is in
   Ajustes, "Con qué pagas". The last Account cannot be deleted, so the pad always
   has one.

6. **Each colour has one meaning**, and none carries it alone:

   | Colour | Means |
   |---|---|
   | Lime | What the reader does: the main action and the Amount being typed. Also this Month, its line and its bar |
   | White | What is chosen, and a closed Month |
   | Mint, with `+` | Money that came in |
   | Amber | Look at this: over the limit, an old copy, no Amount yet |
   | Coral | It failed, or it will be deleted |
   | Grey | A reference: the limit, other Months |

   A Category's own hue lives on its icon and its bar, never on text.

7. **Dark for everybody at the first open, light in Ajustes.** Tema offers Oscuro,
   Claro and Como el teléfono. The dark ground is what the owner chose and what
   sets the app apart. The evidence does not favour it: Nielsen Norman Group finds
   that people with normal vision read better in light mode most of the time, and
   advises against dark by default. So Claro is a full theme and not a concession,
   and it is the one for the sun. In Claro the lime is only a fill, under ink,
   because lime on white does not reach 3:1.

8. **Two families: Gabarito for amounts, titles and buttons, Figtree for the
   rest.** Both are SIL OFL, variable, bundled and with tabular figures: about
   215 KB in place of Inter's 1.7 MB.

9. **The mark is a j lying back**, which is also the line of the month ending
   today. "Anota lo que gastas y relájate" says what the app does, since the name
   does not. The grey mark, asleep, is the one drawing an empty state carries.

10. **The first open is the first movement.** Bienvenida, the pad, Inicio. A new
    install is seeded with the Account "Efectivo" and fifteen short Categories, so
    nothing is asked before the first Amount. The limit is offered on a card after
    the first movement, never before. The seed runs only when the database is
    created: an existing ledger keeps its own Categories.

11. **What is deleted can be brought back, and what cannot asks first.** Deleting
    a movement, a debt or a payment asks nothing and offers Deshacer. Deleting a
    Category or an Identity and replacing the ledger with a copy ask in a sheet
    that says what will be lost, with its figures.

12. **What leaves**: the cover and the page icon, the strip of Views, the trends
    tab, the Savings rate, the manifesto, the manual check of a Backup, the commit
    hash, and the Frequent combos with their launcher shortcuts. The calendar stays
    as a way to jump to a day, inside the sheet that picks the Month. A closed
    Month says "De cada S/ 100 que entraron, gastaste S/ 50". Interest and the CSV
    export stay, one step deeper.

Execution is waves over trunk, tokens and atoms first, each leaving the app usable
on the owner's phone. Between waves the app mixes both looks, as in ADR 026.

## Considered options

| Option | Why not |
|---|---|
| A Guardar button after the Category | One more tap on every movement, to protect against a mistake that costs two |
| Chips that reorder with every use | The frequent ones move just when the finger has learnt them |
| A donut of Categories on Inicio | It says where the money went, not how the month goes; Resumen says it with bars, which compare better |
| A character, such as a coin | It repeats what many finance apps draw and answers no question |
| A bar of icons with no names | Decision 5 |
| Following the phone's theme from the first open | Many people would meet a different app from the one the owner chose |
| Projecting the end of the month | A rent paid on day 2 makes every projection wrong for weeks |
| iOS habits on Android | StatCounter puts Android at about 84 % of Peru, and Google's own warning is that broken conventions cost usability |
| Asking for a name, a limit or Accounts at the start | None is needed to write down one Spend |

## Consequences

- `.claude/rules/ui-components.md` states the target from this ADR on. Until a
  screen's wave lands the code wins, by CLAUDE.md's final rule.
- "View", "Frequent combo" and "Savings rate" leave `CONTEXT.md` with the tickets
  that delete their code.
- The launcher shortcuts become Gasto, Ingreso and Deudas.
- Every screen is checked in both themes, at 360x640dp and at font scale 1.3, and
  a host test holds the contrast of both palettes.
- Yape's purple, Plin's teal and the banks' colours stay out of the brand. An
  Account is told apart by its icon and name, never by a mark that is not ours.
