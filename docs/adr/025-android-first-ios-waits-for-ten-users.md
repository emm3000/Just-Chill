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
   `androidMain`, so a reader opens two trees to follow one screen. 628 files sit in KMP source sets;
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
   SKIE, the `JustChillKit` framework, the Ktor darwin engine and the SQLDelight native driver; in
   `build-logic`, the Kotlin/Native gate legs, `stageSqlDelightSnapshots`, the simulator test setup
   and the `swiftPM` filter; `scripts/ios-token-drift`, the Swift rules, and the iOS lines and
   simulator pool in the agent docs.
4. **`:core:presentation` stays**, as an Android library. Folding it back into `:core:ui` would move
   files and buy nothing, and it keeps a Compose import in the MVI base a compile error.
   `checkComposeFreeViewModels` covers the feature ViewModels.
5. **`:core:domain` and `:core:testing` become `kotlin("jvm")`, in one PR.** `:core:testing` exposes
   the domain as `api`, and a JVM module cannot resolve a KMP module that has only an Android
   target. No `android.*` resolves in the domain, as today. `checkModuleBoundaries` now fails a
   domain source outside `commonMain`, so that rule changes in the same PR.
6. **`:shared` dissolves into `:androidApp`**: the Koin modules, the feature wirings, the backup
   orchestrator, the preference stores and their tests. Its two lifecycle `expect` functions become
   plain functions.
7. **Every other module is one Android library** with `src/main`, `src/test` and, for the migration
   suite, `src/androidTest`. The two `expect` functions of `:core:database`, the SQLite exception
   checks, become plain functions.
8. **Moves carry no logic.** A conversion PR moves files, edits build files and changes imports.
   No package, class or route is renamed. Splitting a screen or renaming a file is another ticket.
9. **The order is consumer before dependency**, because a `commonMain` cannot resolve a plain Android
   or JVM artifact: the iOS half, `:shared`, the seven features, `:core:backup`, `:core:database`,
   `:core:presentation`, then `:core:testing` with `:core:domain`. A last ticket deletes what nothing
   uses by then: the three `justchill.kmp.*` plugins, the KMP gate tasks, the `SHARED` module role
   and the KMP catalog entries. `androidx.lifecycle` replaces the JetBrains ViewModel artifact when
   `:core:presentation` converts.

## Consequences

### Cheaper

- One tree per feature, one screen per screen, one toolchain. Kotlin upgrades stop waiting on SKIE.
- An experiment costs one implementation.

### Dearer

- Coming back means redoing the source-set split on about 600 files and catching the Swift screens up
  with whatever Android became. The tag keeps the starting point, not the work.
- **The schema check can go quiet, and it guards the author's data.** `checkSqlDelightSnapshots`
  reads `src/commonMain/sqldelight` by a hard-coded path and passes when it finds no file, so moving
  the schema would switch it off with the gate green. The `:core:database` ticket first makes the
  check fail when a module pins a floor and has no schema files, then moves the path, and quotes the
  check's report listing every migration and snapshot pair.
- **A module can stop being tested in silence.** `justchill.android.library` puts
  `testDebugUnitTest` on the gate, and `:shared`'s tests join `:androidApp:testDevDebugUnitTest`. No
  JVM convention plugin exists: it is written with `test` on the gate. Each conversion PR states the
  module's test count before and after.
- Two guards end. `java.*` resolves in `:core:domain`. In a feature, only `*ViewModel.kt` and
  `*UiState.kt` stay checked for Compose, where `commonMain` refused it in every file.

### Unchanged

- The SQLDelight schema, its migrations and `databases/`, the `com.emm.data.db` name, the preference
  files and keys, the session store and its Keystore alias, the snapshot format,
  `com.emm.justchill.MainActivity` and the `applicationId`.
- Every package and class name. The back stack restores a route by its class name, and
  `proguard-rules.pro` keeps `core.domain.transaction.TransactionType` by its full name.
- The author's phone holds real data, so an update over the installed release is checked on a device
  before the converted app is released.
- `multiplatform-settings` stays: it is a KMP library with an Android artifact, and replacing it
  would rewrite where the preferences live.
  Amended 2026-12-30 (#1228): it left, because on Android it only wrapped `SharedPreferences`, which
  the app now uses directly over the same file and keys.

### Closed by this ADR

#541, #559, #684, #700, #702 and #703, all of them iOS only.
