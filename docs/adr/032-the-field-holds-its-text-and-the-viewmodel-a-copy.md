---
status: accepted
date: 2026-12-28
---
# The field holds its text and the ViewModel a copy

Amends ADR 012 Decision 1, which put what is typed "in the ViewModel's `UiState` and
nowhere else". The rest of ADR 012 stands, the exception of the pads included.

Compose 1.13 deprecates the fields whose value the caller hands back on every key, and
`VisualTransformation` with them ([release notes, 1.13.0-alpha03][notes]). In their place a
field takes a `TextFieldState`, which holds the text, the selection and what the keyboard
is still composing. Google says that this state "is not directly compatible with the
`StateFlow` backed ViewModel UI state" and gives two ways out ([migration guide][migrate]):
hold it in the ViewModel, or let the ViewModel keep a copy that does not drive the field.
Our ViewModels import no Compose (ADRs 015 and 024), so this is the second way.

The versions checked are those of BOM 2026.12.00: Foundation 1.13.1, its sources included.

**What is stored is the text the field shows at the moment of saving.** Everything below
serves that sentence.

## Decision

### 1. `:core:ui` holds the `TextFieldState`, and nothing outside sees it

A screen calls `rememberTypedText` with the record it edits, the text to start from and
what to tell. It gets a `TypedText`, gives it to the field (`EmmTextField` is the first) and
reads one thing from it, `text`. While the field is on screen that text is the truth.

### 2. The save carries the text

The intent that ends the use of a field carries what the field shows, read in that moment:
`SaveClicked(name.text)`. The ViewModel checks the text that arrives and writes that one,
never its copy. A field ends in one of two ways:

- **A button or the keyboard saves**, as with an account, or a debt for another person.
- **Its sheet closes**, as with the note of the pads, which save when a category or a person
  is tapped. Every way of closing the sheet hands the note over. From then on the draft is
  the only one that has it: the pad shows the draft's note, and the tap stores that same
  one. While the sheet is open nothing under it can be tapped. A note that the ViewModel
  refuses as its sheet closes does not reach the draft: the pad goes on showing the note it
  had, and that is the one the tap stores.

### 3. The copy in `UiState` only draws the page

The field tells its text after each change, and `UiState` keeps it for the button, the
message and the count, and to start the field again after a recreation. The copy follows the
field whatever the text is, also while a save runs: undo brings back texts that no rule of
the field sees, because it skips the `InputTransformation`.

The copy never goes back to a field on screen. Handing it back is what makes a text jump: a
copy one letter late replaces the letter just typed, or breaks the ñ being composed.

A field that appears later needs nothing, because it starts from the copy. That covers a
form that was read, a sheet that opens, and Deshacer, which opens a new pad with the note
already in its draft. Only a text rewritten under a field on screen needs more, as when
Repartir takes a name and empties the field. Then `UiState` carries a `rewriteCount` beside
the text, as it carries `failureCount` beside an error, and the field takes the text again
when the count changes. The name of a category brought it (#1046).

### 4. A text that does not fit is refused in the field, and told apart

`canChange(from, to)` is a plain function that the ViewModel uses too. The field runs it in
an `InputTransformation`, before the text is accepted, so nothing appears and then goes
away. A refused text is reverted whole and goes to `onRefuse`, never to `onTextChange`: it
never becomes the copy. The ViewModel looks at it again before it shows why, because the
field's rule can be one frame old. A form that is saving refuses everything.

This is also the limit of 120 characters of a note. `InputTransformation.maxLengthReject`
is not used, because it tells nobody and would not let an old, longer text be shortened one
letter at a time.

### 5. Formatting stays out of the text

What is drawn and not typed, as `S/` before an amount, is an `OutputTransformation`, which
"is not saved in the `TextFieldState`" ([guide][input]). Buscar stores nothing, so its copy
may be the ViewModel's reading of the text: "12,5" stays as typed in the field while the
copy says "12.5".

### 6. Only the selection goes in saved state, never the text

`rememberTextFieldState` and `TextFieldState.Saver` are not used. Both write the text and
the undo history to saved state ([reference][remember], and the sources), which would keep
on disk a password, and a form that ADR 012 lets die. The selection is saved with the id of
its record, and one saved for another record is dropped.

| What | Activity recreated | Process ended |
|---|---|---|
| The text of a form | Comes back, from `UiState` | Dies |
| The draft of a pad | Comes back, from `UiState` | Comes back, from its mirror in the `SavedStateHandle`, the only one |
| The word of a search in a sheet | Comes back, from `rememberSaveable` | Comes back the next time its sheet is open: at once in Anotar, whose draft keeps the sheet, and when it is opened again in Buscar and in editing |
| The password | Comes back, from `UiState` | Dies, and was never in saved state |
| The selection | Comes back | Comes back on the same record, cut to the text there is |
| The selection of a password | Goes to the end | Dies, and was never in saved state |
| The undo history | Dies | Dies |

The password uses `BasicSecureTextField`, which saves nothing by itself, with a `TypedText`
kept by a plain `remember`: a saved selection would tell how long the password is. It has a
scroll of its own too, because the default one is saved and tells the same.

### 7. A test types where the text is

- A ViewModel test sends the intent with the text and reads `UiState`. It needs no Compose.
- A test of a page types with `performTextInput` and calls `waitForIdle()` before it reads
  what was told, because the field tells it after the change.
- Composition (ñ, accents) is tested on the atom, through the `InputConnection` of its view.
- Each form that stores a text tests the sentence at the top over its real ViewModel, by
  comparing what is shown with what is stored: after an undo, after a save that fails, with a
  letter and the save in one frame, after a recreation and after the process ends.

## Considered options

| Option | Why not |
|---|---|
| `TextFieldState` in the ViewModel, which Google encourages | It brings Compose into `:feature:*`'s ViewModels, breaks `checkComposeFreeViewModels` and puts a mutable object beside an immutable `UiState`. What it buys, no copy, does not pay for that |
| A plain holder in `UiState` copied both ways | The field cannot tell a late copy from a new text, so either it drops what was typed or it guesses |
| The old signature over the new state, with no change for any caller | The same copy both ways, hidden inside the atom |
| The `TextFieldState` held by each screen | Every screen would repeat the saver, the telling and the refusal, and one that reached for `rememberTextFieldState` would save a password |
| Storing the copy | It was the first form of this decision. The copy can differ from the field: after an undo, by one frame, or by a text that one of the two refused. What the reader saw was then not what was stored |
| Bringing the copy up to date just before each save | The same two sources, equal only while every save remembers to do it. An intent that carries the text cannot forget |
| Refusing in the ViewModel and correcting the field afterwards | The letter appears and leaves, and the correction arrives late, over what was typed since |
| Staying on the deprecated fields | It holds until Compose removes them. #998 lets no warning in |

## Consequences

- The copy can be one frame behind the field. The button can be too, so a tap in the very
  frame of the first letter can find it still off. Nothing wrong is stored.
- A letter typed in the very frame of a recreation is lost, and the field shows so.
- A refusal changes the text while the keyboard composes, and Compose then starts the
  keyboard again. Any refusal in an `InputTransformation` does this.
- Undo does not reach past a recreation.
- Compose 1.14 brings `onTextChanged` on the state, called at each change
  ([release notes, 1.14.0-alpha01][notes]). When it is stable it replaces the collection
  inside `TypedText`, and no caller changes.
- The two forms of `EmmTextField` live side by side until the last caller of the old one
  moves. The order is in #997.

[notes]: https://developer.android.com/jetpack/androidx/releases/compose-foundation
[migrate]: https://developer.android.com/develop/ui/compose/text/migrate-state-based
[input]: https://developer.android.com/develop/ui/compose/text/user-input
[remember]: https://developer.android.com/reference/kotlin/androidx/compose/foundation/text/input/rememberTextFieldState.composable
