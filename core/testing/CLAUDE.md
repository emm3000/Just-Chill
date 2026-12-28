# :core:testing — CLAUDE.md

Test-fixture module, a Kotlin JVM library (`justchill.jvm.library`, ADR 025 Decision 5). `com.emm.justchill.core.testing`. Depends on `:core:domain` only.

- `FakeTodayFlow` — a controllable `TodayFlow`; use in place of `ClockTodayFlow`, whose self-rescheduling `delay` hangs `runTest`.
- `RecoveringRead` — a read that fails until `isReadable` is set and counts its `attempts`; use it for a page that reads again after a failure.
- `FakeBackupAvailability` — a fixed `BackupAvailability`; pass `true` or `false` to pin the snapshot backup door.
- `NoOpDiagnosticsLogger` — a `DiagnosticsLogger` that drops every warning, for a graph that must resolve one and never asserts on logs.
- `ReadFixtures.kt` — `unfinishedRead()`, `failedRead()` and `readThatFailsAfter(first)`: the flow of a read that never ends, one that fails, and one that fails after its first value.
- `MainDispatcherRule` — a JUnit4 `TestWatcher` that swaps the main dispatcher for tests touching `viewModelScope`. JUnit4 is an `api` dependency for it.

A module gets it through `testImplementation`, never `implementation`; `justchill.android.feature` adds it to every feature. Production code never depends on `:core:testing`; the gate's boundary check allows the edge only from a test configuration, which keeps JUnit4 off every production classpath. It has no tests of its own: `test` is on the gate and runs none.
