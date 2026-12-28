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

## Decision

### 1. The atom creates the `TextFieldState`, and nothing outside `:core:ui` sees it

A screen gives a field two things: `startingText`, read when the field appears, and
`onTextChange`, which sends the intent. `EmmTextField` is the first; `TypedText` is what
holds the state. While the field is on screen its text is the truth, and `UiState` has a
copy, a String as before.

### 2. The copy never goes back to the field

A new `startingText` does not touch a field already on screen. Handing the copy back is
what makes a text jump: a copy one letter late replaces the letter just typed, or breaks
the ñ being composed.

The field tells its text after each change, not during it. It also tells it before the
action of the keyboard runs, or "Listo" would save without the last letter.

### 3. A ViewModel changes a text on screen by counting

A field that appears later needs nothing: it starts from the copy. That covers a form that
was read, a sheet that opens, and Deshacer, which opens a new pad with the note already in its
draft. A button that empties its own field belongs to the atom.

Only a text rewritten under a field on screen needs more, as when Repartir takes a name and
empties the field. Then `UiState` carries a `rewriteCount` beside the text, as it carries
`failureCount` beside an error, and the field takes the text again when the count changes.
No field moved so far needs it: the atom gains it with the first that does.

### 4. A text that does not fit is refused in the field, and told

`canChange(from, to)` is a plain function that the ViewModel applies too. The field runs it
in an `InputTransformation`, before the text is accepted, so nothing appears and then goes
away. A refused text is reverted whole and still sent to `onTextChange`: the ViewModel
refuses it by the same rule and shows why. A form that is saving refuses everything.

This is also the limit of 120 characters of a note. `InputTransformation.maxLengthReject`
is not used, because it tells nobody and would not let an old, longer text be shortened one
letter at a time.

### 5. Formatting stays out of the text

What is drawn and not typed, as `S/` before an amount, is an `OutputTransformation`, which
"is not saved in the `TextFieldState`" ([guide][input]). The copy may be the ViewModel's
reading of the text: "12,5" stays as typed in the field while the copy says "12.5".

### 6. Only the selection goes in saved state, never the text

`rememberTextFieldState` and `TextFieldState.Saver` are not used. Both write the text and
the undo history to saved state ([reference][remember], and the sources), which would keep
on disk a password, and a form that ADR 012 lets die.

| What | Activity recreated | Process ended |
|---|---|---|
| The text of a form | Comes back, from `UiState` | Dies |
| The draft of a pad | Comes back, from `UiState` | Comes back, from its mirror in the `SavedStateHandle`, the only one |
| The password | Comes back, from `UiState` | Dies, and was never in saved state |
| The selection | Comes back | Comes back, cut to the text there is |
| The undo history | Dies | Dies |

The password uses `BasicSecureTextField` with a state held in the same way: that field saves
nothing by itself.

### 7. A test types where the text is

- A ViewModel test sends the intent with the text and reads `UiState`. It needs no Compose.
- A test of a page types with `performTextInput` and calls `waitForIdle()` before it reads
  what was told, because the field tells it after the change.
- Composition (ñ, accents) is tested on the atom, through the `InputConnection` of its view.
- The recreation of a field inside a sheet needs a real `recreate()`: the sheet is a window
  of its own, and `StateRestorationTester` does not reach its saved state.

## Considered options

| Option | Why not |
|---|---|
| `TextFieldState` in the ViewModel, which Google encourages | It brings Compose into `:feature:*`'s ViewModels, breaks `checkComposeFreeViewModels` and puts a mutable object beside an immutable `UiState`. What it buys, no copy, does not pay for that |
| A plain holder in `UiState` copied both ways | Two sources of truth. The field cannot tell a late copy from a new text, so either it drops what was typed or it guesses |
| The old signature over the new state, with no change for any caller | The same copy both ways, hidden inside the atom |
| The `TextFieldState` held by each screen | Every screen would repeat the saver, the telling and the refusal, and one that reached for `rememberTextFieldState` would save a password |
| Refusing in the ViewModel and correcting the field afterwards | The letter appears and leaves, and Compose restarts the keyboard when a text being composed is changed from outside |
| Staying on the deprecated fields | It holds until Compose removes them. #998 lets no warning in |

## Consequences

- The copy can be one frame behind the field. Nothing reads it in between except the
  keyboard's action, which Decision 2 covers.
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
