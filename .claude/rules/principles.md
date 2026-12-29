---
paths:
  - "**/src/*/kotlin/**"
---

# Design principles

Selected for what this project actually is: a single-developer, local-first Android finance app with an opt-in snapshot backup, no third-party users and no public API. Principles that pay off in a large team or a published library are not automatically worth their cost here.

When two principles collide, the order below decides. A finding against a principle must carry the test that makes it falsifiable; a principle with no test is taste, and taste does not enter review. Readability comes first and has its own test, so "this name confuses me" is a finding only in the form that test gives it.

## 1. Readability — a human with no AI

The owner's goal: a person with no AI opens the tree and finds where a thing lives, what a file is for and where a new thing goes. Every other principle here serves that reader.

**Test: the tree test.** The reviewer runs it before reading the diff.

1. List the paths of the source files the change adds or renames, and nothing else.
2. For each path, write one line: what the file holds, and where its next sibling would go.
3. Open the files and compare.

A wrong guess is a blocking finding, never polish. It names what misled (the package, the prefix, the role suffix, a word that means something else elsewhere) and proposes a better name or place. A finding that cannot name both is taste and is dropped. The grammar the paths follow is `naming.md`, Files and packages.

**Test: the reader test.** The reviewer runs it right after the tree test, on every production source file the change adds, with only that file open: no neighbour, issue, PR body, ADR or guide.

1. Read the file once, top to bottom.
2. Write one sentence: what it does, and why the app needs it instead of the plain Kotlin or Compose way. An enum or a data class owes only the first half.
3. List each line a reader would delete or rewrite as odd. Its reason is in a name in the file, or in the name of a test that goes red without the line.

A file fails when the sentence does not come, when a caller proves any part of it wrong, or when an odd line has no such reason. That is a blocking finding. It names the line and the fix, in this order: delete the piece and use the plain way, make it simpler, give it a better name, add the test. A finding that names no line and no fix is taste and is dropped.

A defect of either kind in a file the change does not touch is a follow-up of its own, never dropped and never fixed in passing.

## 2. Flat control flow

A function reads top to bottom, with its happy path at the lowest indentation.

- **Guards first.** Each precondition, refusal and empty case leaves the function at the top; the happy path comes last.
- **No `else` after a branch that left.** Once a branch returns, throws, breaks or continues, the code that follows sits outside any `else`.
- **A two-way choice of a value is one expression**, `if (...) a else b`, with no nested choice. More values are a `when` or a named step.
- **A closed set is matched exhaustively**: a `when` over the `sealed interface` with no `else`, never an `if` chain over the same cases. The one exception is a single `DomainException` that matters: `kotlin-style.md`, Kotlin idioms.
- **A named step instead of nesting.** When nesting hides the happy path, the inner block becomes a function named for what it does.

**Test:** point at the line where the happy path is indented deeper than a refusal, or at the `else` that follows a branch that left. detekt caps nesting and returns, guards included; a function that needs more guards than it allows does several things, so split it.

## 3. YAGNI

Do not build for a requirement that does not exist yet. No extension points for hypothetical variants, no configuration nobody sets, no abstraction with one implementation.

Weigh every "we might need it later" against the app's own history of overbuilding and later deletion: the row-replication sync engine ran for ten productive minutes before ADR 009 removed it.

A guard, a sealed member or a test for a state no production caller reaches is deleted, even when a ticket asks for it: the ticket is what is wrong.

**A state that can be reached is not enough either.** A rare case gets a ticket only when one of these holds:

1. It stores, changes or loses data, or what somebody typed.
2. The app crashes, or leaves the reader with no way out.
3. A person reached it by hand, using the app.

A case that only a script reproduces, as two taps milliseconds apart, and that at worst looks odd for an instant, is told to the owner in one line and left alone.

**The brake:** when a fix needs a new class with state, or a second exception to a rule, stop and ask whether the rule is what should go. The sheets of a covered page took three tickets, each an exception to the one before, and #1111 deleted the rule whole.

## 4. KISS

The simplest design that satisfies the requirement wins. Clever wins nothing.

## 5. Make illegal states unrepresentable

In Kotlin this buys more than most classic acronyms.

- Model identifiers and constrained values as value classes, not raw primitives — `AccountId`, `LoanId`, `Money`.
- Model mutually exclusive states as a `sealed interface`, not as a set of nullable flags (`AuthUiState.Form` / `CheckEmail`, `SessionStatus`). If two booleans can never both be true, they should not both exist.
- Never derive identity from displayed content. Two elements that render the same text are not the same element. Key shared state by an explicit id the caller owns, never by the text itself.
- An invariant the schema can hold belongs in the schema: the category/type relation is a composite foreign key (ADR 008), because the restore path reaches the database without passing through a use case.

## 6. Fail fast

An object that exists is valid. Validate in `init` with `require` and reject the construction otherwise.

Do not return a silently degraded object and let the caller discover the problem later.

## 7. SLAP — one level of abstraction per function

A function either orchestrates named steps or performs one step. Never both. This is the rule that most directly serves readability.

## 8. SOLID

| Letter | Status here |
|---|---|
| **SRP** | Adopted. One reason to change per class. **Test:** an SRP finding names the *two unrelated reasons* the unit would change; if the reviewer cannot name two, it is not a finding. |
| **ISP** | Adopted. Small, purpose-built interfaces. |
| **DIP** | Adopted, and it is the layer seam. The domain declares the interface, the infrastructure implements it — see `architecture.md`. **Test:** a DIP finding points at a forbidden import line or a module dependency that should not exist. |
| **OCP** | Adopted **only after the second real variant appears**. Applied early it is YAGNI with a respectable name. Rule of three — duplicate twice, abstract on the third. |
| **LSP** | Low ceremony. Inheritance is rare here; sealed hierarchies and composition make it nearly moot. |

## 9. DRY — with the caveat that matters

DRY is about **one source of truth for a piece of knowledge**, not about code that looks alike.

In a layered architecture the two get confused constantly. A domain model, a SQLDelight row and a `UiState` will often carry the same field names. Collapsing them "because DRY" couples the layers and destroys the architecture: a schema change then reaches the UI directly. Those shapes change for different reasons, so they are not duplication. Mapper files exist precisely to keep them apart.

Real DRY violations are duplicated **rules**: the same due-date calculation in two places, the same validation in three. Those get extracted. *Duplication is far cheaper than the wrong abstraction.*

## 10. Supporting principles

- **Composition over inheritance.** Idiomatic in Kotlin and required by Compose.
- **CQS.** A function either changes state or answers a question, never both. This maps onto MVI directly: intents command, state answers.
- **Tell, don't ask.** Give the domain model the behavior instead of pulling its fields out and deciding elsewhere (`LoanBalance.remaining`, `hasLocalChangesSince`).
- **Principle of least astonishment.** A reader should be able to guess what a name does and be right.

## Deliberately not adopted

- **Boy Scout Rule as usually stated.** Opportunistic cleanup pollutes the diff and makes the commit unreviewable. Bounded version — cleanup is allowed inside a file you are already changing for the work unit's own reason. Anything else becomes its own commit.
- **Law of Demeter as a law.** In Compose and MVI, reading `state.loan.personName` is normal, and enforcing the law produces wrapper bloat. Treat it as a smell worth noticing, not a rule to obey.
- **Comprehensive KDoc.** See `kotlin-style.md`. The code explains itself or it gets renamed.

## Rejected on sight

- A dumping ground: `Utils`, `Helpers`, `Common`, `Misc`, as a file, a class or a package. A function lives beside the type it serves.
- A check against a state the type system already forbids.
- A silent fallback: a missing value is a failure mode or a typed absence, never a default zero or an empty string that reads as data.
- Performance work with no measurement behind it.
- `Legacy*` names, or a flag that keeps an old path alive beside its replacement.

The open tension, unresolved: YAGNI and Clean Architecture pull against each other, since Clean Architecture is speculative generality by design, and this repo already paid that bill once in the sync layer.

## Patterns

Use a design pattern when it names a problem you actually have. Do not introduce one to demonstrate that you know it. A pattern applied without the problem is complexity with a nice label.

Already worth staying consistent with: Repository, Use Case (command object), Mapper, Observer (`Flow` / `StateFlow`).
