---
status: accepted
date: 2026-12-27
---
# Noche: what is left comes first, and a category tap saves

Supersedes ADRs 021 and 026. Amends ADR 022: the list as home and the pushed pad
stay, the five-slot bar goes. Amends ADR 015: the list leaves `:feature:transaction`.
The monthly limit is ADR 029, the debts the reader owes are ADR 030 and the copy
brought back from the account is ADR 031, because each one changes how the ledger
is kept.

The owner rejected ADR 026's page on the day it was accepted, "feo, sin sentido,
sin experiencia de usuario", and asked for "algo vendible o atractivo para los
usuarios, diseño amigable, intuitivo". Four directions were drawn and the owner
chose Noche: near-black ground, one lime accent, the amount first, the month as a
line, the Category picked in one tap. Every screen and state is on
https://claude.ai/artifact/9MkUXpPwCFQMzYSYj9bHNg, an input and not a deliverable:
where a board and this text differ, the text wins.

## Decision

1. **Inicio answers "how am I doing this month" before anything else.** It takes
   the place of Movimientos: the answer on top, the days below, search and Ajustes
   in the header. With a limit it reads "Te quedan S/ 642.50" and what that gives
   per day; without one, "Gastaste S/ 1,157.50" and the difference with the same
   day of the month before.

2. **The month is a line.** It is the Running spend, and it ends today with a dot.
   It has one reference at a time and never a projection:

   | State | What it shows |
   |---|---|
   | With a limit | A dotted line at the limit |
   | No limit | The line of the month before, in grey |
   | First movement ever | A dot, "Tu línea empieza aquí", with no comparison and no figure per day |
   | Over the limit | "Te pasaste S/ 86.40", and the line's end in amber |
   | A closed month | A white line and what was spent, never "te quedan" |
   | Could not be read | No line and no zero: the failure and Reintentar |

   The figure on top is everything spent in the Month, the same one Resumen shows
   and the days add up to. The line and the comparison stop at today. The two part
   only when a movement is dated after today, which takes a clock that was moved
   back: the figure counts that movement, because its money is gone. TalkBack gets
   the line as one sentence with the same figures.

3. **A Category tap saves.** Decided by the owner on 2026-12-27. Anotar, the
   digits, the Category: two taps plus the digits, where the old pad took two when
   its guess was right and four when it was not. There is no Guardar button.
   - The pad opens on a Spend, today, with the last Account used.
   - The chips are the Categories of that type, in as many rows as the window holds:
     five on a common phone, three on the smallest. First the ones used most in the
     three Months before this one, the latest used first on a tie; then the rest, the
     oldest first, and by name when they were created together. A new install starts in
     the seed's order, and whoever has Categories of their own starts with the ones
     they use. That order holds for the whole Month, so a chip never moves under a
     finger that has learnt its place.
   - The last chip is the exception: the Category of the last movement saved in one
     that has no chip. What was picked from "Más" or has just been created is at hand
     the next time. It is read from the movements, so nothing new is stored.
   - "Más" holds a search, every Category, "Nueva" and "Guardar sin categoría".
     What was searched and does not exist can be created from there. A Category
     created from the pad saves the movement in it, and the button says so: "Crear
     y guardar S/ 18.00".
   - The keypad has a decimal point in place of "00", so S/ 18 is two keys.
   - Two rules of ADR 021 stand: the type is chosen in words, with no `±` key, and
     `MainActivity` stays upright.

4. **What was just done can be taken back.** A wrong Category costs two taps and no
   typing. Every save from a pad and every deletion shows a notice with Deshacer,
   "Guardaste S/ 18.00 en Comida":

   | Action | What Deshacer reverses | What ends the notice |
   |---|---|---|
   | A movement saved, with a Category or without | Deletes it, and the pad comes back with its type, Amount, Account, date and note to ask for the Category again: "Ya no está guardado. ¿En qué fue?". A Category created on the way stays | Its time, or any page that opens with a pad or a button pinned to the bottom |
   | A debt saved | Deletes it, and its pad comes back with direction, Amount, date, note and Interest to ask for the Person again | The same |
   | A payment saved | Deletes every Payment that save wrote, one for each Loan it reached (ADR 030), and its pad comes back with Amount, method, date and note | The same |
   | A movement or a payment deleted | The same row comes back. No page opens | The same |
   | A debt deleted | The debt comes back with the Payments that went with it, and none that was deleted before | The same |
   | Any of these, then another write to the ledger: an edit, a split, a Restore, an Account or a Category deleted | Nothing. It could bring back a row that no longer fits | That write |
   | Any of these, then the process ends | Nothing. What was done stays done, and its row still opens | The end of the process: a notice is never restored |

   - Its time is 10 seconds, longer when the phone's accessibility setting asks for
     more, and it runs while the app is in the background. It outlives a change of tab
     or of page when the page has neither, and signing out or deleting the Identity, which do not touch the
     ledger. There is one with Deshacer at a time: the last thing done takes the place
     of the one before. A message with nothing to press never takes its place: it is
     drawn above it, so Deshacer stays where it was.
   - The write of a Deshacer is not another write: it ends its own notice and leaves one
     that came after it. Its pad comes back only if its own notice is still the one
     shown.
   - With TalkBack on it has no time, because Android stretches the 10 seconds only
     for someone who changed that setting. It is read without taking the focus, and it
     ends with Deshacer, with its own action "Descartar", or as in the table.
   - A Deshacer that fails changes nothing: the notice says so, keeps the button and has
     its whole time again. When the notice has already ended, a message with nothing to
     press says it.
   - An edit, a split and the limit have no Deshacer. Each has a button of its own and
     can be put back by hand, and the split says how.

   While saving:
   - TalkBack says what a chip does before it is pressed, "Guardar S/ 18.00 en
     Comida".
   - The first tap wins. The save is marked as running in the same call, so every
     later tap on a chip or a key does nothing until it ends. Two quick taps never
     write two movements.
   - With no Amount, a chip saves nothing and selects nothing: "¿Cuánto fue?"
     turns amber and is read aloud.
   - When the save fails the pad keeps everything typed: "No se guardó. Toca la
     categoría otra vez".
   - Once the notice is gone the row opens the movement, and its Category changes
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

   A Category's own hue lives on its icon and its bar, never on text. An Amount is
   always a figure: a day of the calendar says what was spent, it is not tinted.

7. **Dark for everybody at the first open, light in Ajustes.** Tema offers Oscuro,
   Claro and Como el teléfono. The dark ground is what the owner chose and what
   sets the app apart. The evidence does not favour it: Nielsen Norman Group finds
   that people with normal vision read better in light mode most of the time, and
   advises against dark by default. So Claro is a full theme and not a concession,
   and it is the one for the sun. Lime on white does not reach 3:1, so in Claro it is
   only a fill: under ink on a button, inside an ink line on the month's bar.

8. **Two families: Gabarito for amounts, titles and buttons, Figtree for the
   rest.** Both are SIL OFL, variable, bundled and with tabular figures: about
   215 KB in place of Inter's 1.7 MB.

9. **The mark is a j lying back**, which is also the line of the month ending
   today. "Anota lo que gastas y relájate" says what the app does, since the name
   does not. The grey mark, asleep, is the one drawing an empty state carries.

10. **The first open is the first movement.** Bienvenida, the pad, Inicio. A new
    install is seeded with one Account and fifteen short Categories, so nothing is
    asked before the first Amount. The limit is offered on a card after the first
    movement, never before. The seed runs only when the database is created: an
    existing ledger keeps its own Categories. It writes them in this order, one
    millisecond apart, which is the order the pad starts with:

    | Category | Type | Icon | Colour | `categoryId` |
    |---|---|---|---|---|
    | Comida | Spend | `food` | orange | `9d2a0c6e-9d3b-4a2e-9d71-1a3e8d5a6b02`, was Restaurantes |
    | Transporte | Spend | `car` | blue | `a1b2c3d4-5f6a-4e9a-b1c2-3d4e5f6a7b06`, as today |
    | Mercado | Spend | `groceries` | green | `c3c1d0a2-8f12-4b9e-9a36-1c4d2f0b2f01`, was Supermercado |
    | Salidas | Spend | `party` | pink | `f31e1909-e932-43a7-a2fc-e0557451aac5`, new |
    | Casa | Spend | `home` | purple | `09c7773a-a191-42b2-9417-a9b995ab6f3d`, new |
    | Salud | Spend | `hospital` | red | `10b3cefe-2596-4d83-b7d3-78d0a635c23a`, new |
    | Servicios | Spend | `utilities` | yellow | `a7b8c9d1-2e3f-4b4c-f5a6-b7c8d9e10c`, was Servicios básicos |
    | Ropa | Spend | `clothes` | teal | `1ba72ee1-415e-4a08-bae4-a14a007a0da8`, new |
    | Estudios | Spend | `education` | brown | `75cb7353-7497-4654-a4d0-f1aa9f6cf791`, new |
    | Regalos | Spend | `gift` | pink | `af82f121-30f3-4331-bb7f-c726f2a4af3c`, new |
    | Otros | Spend | `wallet` | gray | `22055941-7de6-43f4-97ed-0d0bcb305b39`, new |
    | Sueldo | Income | `salary` | green | `e2f3a4b5-6c7d-4f8a-d9e1-f2a3b4c501`, as today |
    | Ventas | Income | `shopping` | blue | `08aa808c-0165-4bdc-a15d-8b49a073dee0`, as today |
    | Propinas | Income | `tips` | yellow | `b9625963-dbb7-4c76-8393-e0bd15f12b3c`, as today |
    | Otros | Income | `wallet` | gray | `ee8698c7-5c11-419d-a6bb-0242e931c6b0`, as today |

    The Account is "Efectivo", type `Cash`, `accountId`
    `ec1cf1d3-48e3-4237-9aa0-1dd9be3e6da3`. An id names one thing for good: those of
    the Categories that leave the seed are not given to another.

11. **What is deleted can be brought back, and what cannot asks first.** Deleting
    a movement, a debt or a payment asks nothing and offers Deshacer. Deleting a
    Category or an Identity and replacing the ledger with a copy ask in a sheet
    that says what will be lost, with its figures. An Account goes only while no
    movement uses it, so there is nothing to lose: it neither asks nor offers
    Deshacer.

12. **What leaves**: the cover and the page icon, the strip of Views, the trends
    tab, the Savings rate, the manifesto, the manual check of a Backup, the commit
    hash, and the Frequent combos with their launcher shortcuts. Income by Category
    leaves Resumen, which says what came in as one figure: few people have more than
    two sources, and Buscar filters by Category. The dot that asked for the backup
    consent leaves the bar, because the consent is now the last step of signing in and
    Ajustes keeps saying it when the answer was "Ahora no". The calendar stays as a
    way to jump to a day, inside the sheet that picks the Month. A closed Month says
    "De cada S/ 100 que entraron, gastaste S/ 50". Interest and the CSV export stay,
    one step deeper.

Execution is tickets over trunk, tokens and atoms first, each leaving the app usable
on the owner's phone. What the app does today stays where it is until the screen that
replaces it lands. Until the last one the app mixes both looks, as in ADR 026.

## Considered options

| Option | Why not |
|---|---|
| A Guardar button after the Category | One more tap on every movement, to protect against a mistake that costs two |
| Chips that reorder with every use | The frequent ones move just when the finger has learnt them |
| A notice that survives the process or another write | It would need what it reverses kept on disk, and it could undo into a ledger that has moved on |
| A donut of Categories on Inicio | It says where the money went, not how the month goes; Resumen says it with bars, which compare better |
| A calendar tinted by what was spent | The tint says more or less, never how much, and says nothing to who cannot tell the greens apart |
| A character, such as a coin | It repeats what many finance apps draw and answers no question |
| A bar of icons with no names | Decision 5 |
| Following the phone's theme from the first open | Many people would meet a different app from the one the owner chose |
| Projecting the end of the month | A rent paid on day 2 makes every projection wrong for weeks |
| iOS habits on Android | StatCounter puts Android at about 84 % of Peru, and Google's own warning is that broken conventions cost usability |
| Asking for a name, a limit or Accounts at the start | None is needed to write down one Spend |

## Consequences

- `.claude/rules/ui-components.md` states the target from this ADR on. Until a
  screen's ticket lands the code wins, by CLAUDE.md's final rule.
- Inicio, the sheet that picks the Month, Buscar and the limit are written in a module
  of their own, `:feature:home`. `:feature:transaction` keeps one movement: Anotar,
  Editar and Repartir. The new Inicio is built beside the old list, which stays the home
  until it is replaced whole.
- "View", "Frequent combo" and "Savings rate" leave `CONTEXT.md` with the tickets
  that delete their code.
- The launcher shortcuts become Gasto, Ingreso and Deudas.
- Every screen is checked in both themes, at 360x640dp and at font scale 1.3, and
  a host test holds the contrast of both palettes.
- Yape's purple, Plin's teal and the banks' colours stay out of the brand. An
  Account is told apart by its icon and name, never by a mark that is not ours.
