# ADR 025 — Android first: iOS waits until ten people use the app

- **Status**: Accepted
- **Date**: 2026-12-24
- **Deciders**: Edgardo Muñoz
- **Supersedes**: [ADR 024](024-kotlin-multiplatform-returns-shared-logic-native-ui.md), except its
  Decision 2: `:core:presentation` stays a module (Decision 4 here).
- **Amends**: [ADR 015](015-feature-modules-over-layer-modules.md) — a feature is one source set
  again, and `:shared` leaves the module list.

> Resumen (es): JustChill vuelve a ser solo Android. No es un adiós a iOS, es una pausa: primero
> tiene que funcionar en Android. iOS vuelve cuando 10 personas que no sean el autor usen la app 4
> semanas seguidas, y no antes. Se borran `iosApp/`, los targets de Kotlin/Native, SKIE y `:shared`;
> el código compartido se muda a `src/main` sin cambiar lógica. La última versión con iOS queda en un
> tag. El esquema, las migraciones y tus datos no se tocan.

## Context

Measured on 2026-12-24 against trunk `84251e42`.

1. **The app has one user, its author.** Nothing yet shows that anyone else wants it. A second
   platform multiplies the cost of every experiment and answers none of that.
2. **iOS was built and never shipped.** `iosApp/` is 65 Swift files and 7,817 lines. TestFlight
   waits on owner steps that were never taken (#700).
3. **Every screen is written twice**, the price ADR 024 booked as "forever".
4. **The source sets hide the features.** A feature's ViewModel is in `commonMain` and its screen in
   `androidMain`, so a reader opens two trees to follow one screen. 623 files sit in KMP source sets;
   24 more are iOS only.
5. **This is the second removal.** ADR 011 dropped KMP on 2026-08-26 and ADR 024 brought it back 33
   days later, with no condition that said when. That is what this ADR adds.

## Decision

1. **iOS returns when 10 people other than the author use the app 4 weeks in a row**, and a new ADR
   says so. One person counts when they record at least one movement in each of the 4 weeks. The app
   has no analytics and gains none for this: the author asks them. Until then no ticket, dependency
   or abstraction is justified by iOS.
2. **The tag `kmp-ios-final` keeps the way back.** It is on `84251e42`, the last commit whose gate
   still built and tested the iOS app; PR #717 dropped that leg.
3. **The iOS half is deleted**: `iosApp/`, every `iosMain` and `iosTest`, the Kotlin/Native targets,
   SKIE, the `JustChillKit` framework, the Ktor darwin engine, `scripts/ios-token-drift`, the Swift rules
   and the `compileKotlinIosSimulatorArm64` gate leg.
4. **`:core:presentation` stays**, as an Android library. Folding it back into `:core:ui` would move
   files and buy nothing, and it keeps a Compose import in the MVI base a compile error.
   `checkComposeFreeViewModels` covers the feature ViewModels.
5. **`:core:domain` and `:core:testing` become `kotlin("jvm")`.** No `android.*` resolves in the
   domain, which is a stronger guard than a review. `:core:testing` follows because a JVM module
   cannot consume an Android library, and the domain's tests use its fakes.
6. **`:shared` dissolves into `:androidApp`**: the Koin modules, the feature wirings, the backup
   orchestrator and the preference stores. The four `expect` functions become plain functions.
7. **Every other module is one Android library** with `src/main`, `src/test` and, for the migration
   suite, `src/androidTest`.
8. **Moves carry no logic.** A conversion PR moves files, edits build files and changes imports.
   Splitting a screen or renaming a file is another ticket.
9. **The order is consumer before dependency**, because a `commonMain` cannot resolve a plain Android
   or JVM artifact: the iOS half, `:shared`, the seven features, `:core:backup`, `:core:database`,
   `:core:presentation`, then `:core:testing` with `:core:domain`.

## Consequences

### Cheaper

- One tree per feature, one screen per screen, one toolchain. Kotlin upgrades stop waiting on SKIE.
- An experiment costs one implementation.

### Dearer

- Coming back means redoing the source-set split on about 600 files and catching the Swift screens up
  with whatever Android became. The tag keeps the starting point, not the work.
- **A module can stop being tested in silence.** Its host tests move from `testAndroidHostTest` to
  `testDebugUnitTest`, or `test` for a JVM module. If the new task does not reach `qualityGate`, the
  gate stays green and runs less. Each conversion PR states the module's test count before and after.

### Unchanged

- The SQLDelight schema, its migrations and `databases/`, the `com.emm.data.db` name, the preference
  files and keys, the snapshot format, `com.emm.justchill.MainActivity` and the `applicationId`. The
  author's phone holds real data, so an update over the installed release is checked before a release.
- `multiplatform-settings` stays: it is a KMP library with an Android artifact, and replacing it
  would rewrite where the preferences live.

### Closed by this ADR

#541, #559, #684, #700, #702 and #703, all of them iOS only.
