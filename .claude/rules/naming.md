---
paths:
  - "**/src/*/kotlin/**"
---

# Naming rules

Three combined sources: Uncle Bob (Clean Code), official Kotlin, and professional Android practice. On conflict, that is the priority order.

## Language

- **English for every identifier**, including test fixtures. Spanish appears only in user-data VALUES: `name = "Sueldo"` is data; `val sueldo` is a violation. Name fixture locals by role (`incomeCategory`, `cashAccount`).
- User-facing Spanish addresses the reader as **tú, never vos**. A voseo string is a defect even when it reads well, and a test can pin the wrong one: grep the expectation, not just the source.

## Uncle Bob, applied to Kotlin/Android

| Rule | Bad | Good |
|---|---|---|
| Name reveals intent | `d`, `data`, `tmp` | `accountId`, `filteredTransactions`, `elapsedMs` |
| No disinformation | `transactionList` (it's a `List`) | `transactions` |
| Meaningful distinction | `getLoan` vs `fetchLoan` vs `retrieveLoan` | one verb per concept |
| Pronounceable | `genDtTmStmp` | `generatedAt` |
| Searchable (no magic literals) | `if (days > 3)` | `if (days > BACKUP_STALE_AFTER_DAYS)` |
| Classes: nouns | `DataProcessor`, `Manager` | `LoanRepository`, `ReportViewModel` |
| Functions: verbs | `loan()`, `data()` | `loadLoan()`, `buildState()` |
| One word per concept | `fetch` in one place, `get` in another | pick one and use it across the codebase |
| No humor or jargon | `whack()`, `eatMyShorts()` | `delete()`, `clear()` |

A name that needs a comment to be understood is the wrong name. Rename it instead of explaining it — see `kotlin-style.md`, comments.

## Official Kotlin

- **Classes / objects / interfaces**: `PascalCase` — `ReportViewModel`, `UiState`
- **Functions / properties**: `camelCase` — `loadLoan()`, `isLoading`
- **Constants** (`const val`, companion, top-level): `SCREAMING_SNAKE_CASE` — `RESEND_COOLDOWN_MS`
- **Packages**: `lowercase.nounderscores`, under `com.emm.justchill.<core|feature>.<name>`
- **Backing properties**: `_` prefix + same name — `_state` / `state`
- **Lambdas**: use `it` only if the context is obvious in 2 lines or fewer; otherwise name the parameter
- Prefer `val` over `var`; prefer extension functions over utility classes

## Files and packages

A path answers "what is this" before the file is opened. `principles.md`, the tree test, is how a review checks it.

- **One package per screen**, inside the feature's package. A feature with one screen keeps it at the root.
- **One prefix per screen.** The package and every file of the screen use the same words: `EditCategoryScreen.kt`, `EditCategoryViewModel.kt` and `EditCategoryUiState.kt` belong in `editcategory/`. A package whose files carry another word makes the reader learn two words for one screen.
- **The role is the suffix**, always: `Screen`, `ViewModel`, `UiState`, `Intent`, `Effect`, `Entries`, `Routes`, `Module`, `Sheet`, `Dialog`. A bare `EditCategory.kt` would not say it is a screen.
- **What two screens of a feature share** goes in a package named for what it draws or does, or at the feature's root. Never `common`, `shared` or the other screen's package.
- **One word per feature in every module.** `loan` is `loan` in the domain, the database, the presentation layer and the feature.

It binds a new screen and a new file. Older packages do not comply yet (`:feature:profile` keeps Ajustes and the page that brings a copy together at its root, and `:feature:transaction`'s `capture/` holds `AddTransaction*`): they move in their own tickets, because a move mixed with a behaviour change cannot be reviewed.

## Patterns by layer

| Type | Pattern | Examples |
|---|---|---|
| Domain model | `{Entity}`, no suffix, in `core/domain/.../<entity>/` | `Loan`, `Transaction` |
| Insert / update payload | `{Entity}Insert`, `{Entity}Update` | `TransactionInsert`, `LoanUpdate` |
| Identifier | value class `{Entity}Id` in `shared/EntityIds.kt` | `AccountId`, `LoanId` |
| UseCase | `<Verb><Subject>UseCase`, `operator fun invoke` | `CreateLoanUseCase`, `SplitSpendUseCase` |
| Repository (interface) | `{Entity}Repository` in `:core:domain` | `LoanRepository` |
| Repository (impl) | `Default{Entity}Repository` in `:core:database` | `DefaultLoanRepository` |
| Local source / mappers | `{Entity}LocalDataSource`, `{entity}Mappers.kt`. The local model is the class SQLDelight generates; a `{Entity}Entity` exists only when several queries feed one mapper | `LoanLocalDataSource`, `LoanEntity` |
| ViewModel | `<Feature>ViewModel` | `ReportViewModel` |
| UiState | `<Feature>UiState` — data class, all fields `val` | `ReportUiState` |
| Intent | `<Feature>Intent` — sealed interface, past tense or noun-verb | `MonthSelected`, `ShareClicked`, `ScreenShown` |
| Effect | `<Feature>Effect` — sealed interface, describes the effect | `NavigateBack`, `ShowError` |
| Presentation model | `<Thing>Ui` with a `toUi` mapper | `TransactionUi` |
| Koin module | `<feature>Module` in the feature root; its `:androidApp` half is `<feature>Wiring` in `wiring/<Feature>Wiring.kt` | `loanModule`, `loanWiring` |
| Screen / entries / route | `<Feature>Screen`, `<Feature>Entries.kt`, `<Feature>Route` | `ReportScreen`, `reportEntries`, `ReportRoute` |
| Atom | role name, file matches, under `core/ui/atoms/` | `HeaderButton`, `MainButton`, `ListRow` |
| Exposed Flow/StateFlow | name without the `Flow` suffix | `val accounts: Flow<List<Account>>`, not `accountsFlow` |
| Booleans | `is`, `has`, `can`, `should` prefix | `isLoading`, `hasLoans`, `canResend` |
| Callbacks in a Composable | `on` prefix | `onIntent`, `onBack`, `onDismiss` |
| Suspend fun | name it as if it were synchronous | `fetchById()`, not `fetchByIdSuspend()` |
| Test method | backtick sentence naming the rule | `` `refuses while live dependents exist`() `` |

## Additional rules

- `Intent` names describe **what the user did**, not what the ViewModel should do: `DeleteClicked`, not `TriggerDelete`.
- `Effect` describes **the resulting effect**, not the action: `NavigateBack`, not `GoBack`.
- A private ViewModel function takes the `handle` prefix only when it groups several sub-cases. If it does one thing, name it directly: `loadLoan()`, not `handleLoadLoan()`.
- Avoid redundant prefixes inside a scope: inside `EditLoanViewModel`, `loadLoan()`, not `loadEditLoan()`.
- A test expectation is pinned to the rule, not to the current output.
