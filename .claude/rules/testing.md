---
paths:
  - "**/src/**/*Test.kt"
  - "core/testing/**"
---

# Testing rules

The libraries, the test names and the waiting rule are root `CLAUDE.md`, Test stack; the fixtures are `core/testing/CLAUDE.md`. This file is what a test must prove and how it is shaped.

## What a test is

- It names one rule. A name that needs "and" is two tests.
- It asserts what a caller observes: the emitted state, the effect, the row written, the request a fake received. Never a private call sequence.
- It can fail. Before a test counts as proof, break the rule it names and watch it go red; a test offered as proof of a fix goes red when the fix is reverted. The PR body quotes the failing line.
- Its expectation comes from the rule, never from the output the code prints today.

## Fakes first

- A new test class passes a hand-written fake for an interface this repo owns. `FakeCategoryRepository` (`:core:domain`'s tests) is the shape: it implements the interface, holds its data in memory and exposes one way to feed it.
- A fake one module uses lives beside its tests; one that two modules use moves to `:core:testing`.
- MockK stays where it is already used. A case added to a class that mocks follows that class; no rewrite in passing.
- MockK is still right for a type this repo does not own and cannot build, such as Ktor's `HttpResponse` or an Android `Context`.
- A fake that needs a stub per test says the interface is too wide. Split the interface.

## ViewModel tests

- Collect `state` and `effect` into lists before the first intent, drive `onIntent`, then assert the recorded sequence. `AccountsViewModelTest`'s `recordPages` and `recordEffects` are the pattern; the repo has no Turbine.
- A final state is read once, after `runCurrent()` or `advanceUntilIdle()`.
- Time is the test's: `runTest`'s virtual clock, a fixed `Clock`, a fixed `TimeZone`. Never `Thread.sleep`, never the device's date.
- A ViewModel that loops on time never lets `runTest` finish: cancel its `viewModelScope` in the test, as `TransactionDateEndToEndTest` does.

## Rejected

- A mock of an interface you own, in a new test class.
- A test that stays green when the function body is deleted.
- A test of what the compiler already enforces, or of a data class's `copy` and `equals`.
- A test for a state no production caller reaches (`principles.md`, YAGNI).
- Deleting a test in silence: the PR body lists it with the rule it covered and the test that still covers it, or why the rule is gone.
