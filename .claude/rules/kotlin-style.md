---
paths:
  - "**/src/*/kotlin/**"
  - "**/*.kts"
  - "build-logic/**/*.kt"
---

# Kotlin style rules

Readability is the goal these rules serve. When a rule and readability disagree, say so instead of silently picking one.

## Explicit types

Declare the type on every property and every local `val` / `var`.

| Case | Write |
|---|---|
| Local value | `val remaining: Money = balance.remaining` |
| Property | `private val accounts: StateFlow<List<Account>> = ...` |
| Function return | `fun loadAccount(): Account` — always, including single-expression functions |
| Abstraction matters | `val accounts: List<Account> = mutableListOf()` — declare the supertype, not `MutableList` |

Declare the **supertype** whenever the caller should depend on the abstraction rather than the concrete implementation: `List` over `MutableList`, `Flow` over `MutableStateFlow`, the interface over the implementation.

Omit the explicit type only when it would be pure noise:

- The right-hand side is a constructor call that already names the type: `val insert = TransactionInsert(...)`.
- Delegated properties where the delegate makes the annotation unwieldy: `val vm: AuthViewModel = koinViewModel()` is fine, but do not contort a `by remember` chain to satisfy this rule.
- Lambda parameters whose type is fixed by the receiver and obvious in context.

Primary constructor parameters always carry their type — Kotlin requires it.

## Comments

The code says what it does, so most files have none. A comment says **why** something is there, when a reader who opens the file with no issue, ADR or guide at hand would take it for a mistake or for too much. It is one to three lines of `//`, alone on their lines, right above what they explain, in English and in the present tense. An issue number may close it, never replace the reason.

```kotlin
// A fast double tap on a sheet also presses what is under it: it stored a payment nobody asked for (#1071).
```

Never: what the code already says, KDoc, `/* */`, a `//` after code, a banner, commented-out code, a `TODO`. `checkKotlinComments` fails the gate on a fourth line and on every form but `//` alone on its line; the rest is the reviewer's.

A reason goes to the first of these that can hold it:

1. **A name.** A better name, a type, or an extracted function whose name states the reason — see `naming.md`.
2. **A test.** Its name states the rule, and it fails when someone breaks it. Prefer it for anything that breaks in silence: the installed database name, an exclusive bound, an ordering.
3. **A comment**, beside the code it explains.
4. **The module's `CLAUDE.md`**, for what spans several files and no host test can see. For `build-logic` and the root build file that is `build-logic/CLAUDE.md`, created with its first line.
5. **An ADR**, for a decision.

A reason is written once, in the present tense, with no history. One that fits none of them is not needed. A `TODO` is a GitHub issue. If three lines are not enough, the code is what is wrong. A warning is never deleted before its new home exists. A pure `git mv` changes no content.

Comments in `libs.versions.toml`, YAML, SQL, shell and ProGuard files are outside this rule.

When you delete code, delete it. Git has the history.

## Kotlin idioms

- Prefer `val`. Reach for `var` only when reassignment is the point.
- Prefer extension functions over utility classes and `object` holders.
- Prefer expression bodies for functions that are genuinely one expression, with the return type still declared.
- Prefer `sealed interface` over `enum` when the variants carry data.
- Use `require` / `check` in `init` to reject invalid state at construction — see `principles.md`, fail fast.
- A dependency is a constructor parameter with no default value. A default lets a forgotten argument compile against the real dependency.
- A choice over a sealed type is a `when` that names every member, never `else` and never `if (x is A) … else …`: both swallow the member added next.
- A compiler warning is an error, in tests too. Solve it at its cause, never with `@Suppress`. An unused return value is read before it is discarded with `val _: Type`, because it can be a failure that nobody hears.
- Destructure by position with square brackets, `val [keep: List<A>, delete: List<A>] = ...` and `{ [name: String, count: Int] -> }`. Parentheses match by property name, and the compiler rejects a name that is not a property. `build-logic` keeps parentheses: its language version is older than 2.5.
- A signature that fits in 120 columns sits on one line; detekt's formatting rules rewrite a hand-wrapped short one.

## Forbidden in production

`!!`, `lateinit var`, `GlobalScope`, `runBlocking`, and a dependency instantiated inside the class that uses it. A test may use the first four. The check prints nothing:

```
rg -n -e '!!' -e 'lateinit var' -e 'GlobalScope' -e 'runBlocking' -g '**/src/**/*.kt' -g '!**/src/*[tT]est*/**' -g '!core/testing/**' -g '!build-logic/**' .
```

## One public type per file

A `.kt` file holds one public top-level type, or one public composable, and carries its name. Private helpers only it uses may share the file. Three kinds of file hold a set on purpose and are named for the set: `EntityIds.kt`, `<Feature>Routes.kt` and a versioned backup format (`BackupV1.kt`).

It binds a new file, and an existing file from the moment a change would add a type to it. Some older files hold several types, as `ProfileUiState.kt` does: each is split in its own ticket, never inside another diff.

## Complexity limits

detekt enforces them on the gate (ADR 018). The numbers live in `config/detekt/detekt.yml` and nowhere else: nesting depth, real returns per function (a labeled return out of a lambda is not one), functions per file, cyclomatic complexity, and function length, which holds in tests too, except the migration tests. Nested `also` / `apply` / `run` / `let` chains get refactored into named intermediate functions or an early return. `@Composable` and `@Preview` functions are exempt from the length limit — see Compose sizing below, where decomposition is the measure instead.

A finding is fixed in code or its rule is changed in that file; there is no baseline. Passing the gate is necessary, never sufficient: a reviewer may require a change no rule forbids.

### Compose sizing

Function length is a weak signal in Compose: a flat 200-line layout reads fine, a 60-line one with remembered state and nested conditionals does not. The repo measures **decomposition, not length**: one file carrying state, layout *and* N sub-components fails review. Both routes count equally, a component package (`feature/report/components/`, `feature/transaction/capture/components/`) or sibling files in the feature package (`feature/profile/`, `feature/account/`).

A parameter carrying a default does not count toward coupling: the number that matters is what every caller must supply, which is Compose's own idiom. The length and decomposition limits own what a composable builds out of what it receives.

### Check before committing

1. Too deep to read? Extract a function.
2. A chain of `else if`? Use `when`, or extract functions.
3. A function doing several things? Split it — see `principles.md`, SLAP.
4. Nested `also` / `apply` / `run` / `let`? Refactor into named steps.
