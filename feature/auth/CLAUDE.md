# :feature:auth — CLAUDE.md

Sign-in and sign-up for the snapshot-backup account (ADR 009): the email/password form, the Google button, and the "revisa tu correo" step after a sign-up that needs confirmation. One package, `com.emm.justchill.feature.auth`, in one source set: `AuthViewModel` with its `UiState` / `Intent` / `Effect`, `authModule`, the `GoogleSignInLauncher` port with `GoogleSignInResult`, `AuthScreen` with its two steps, `AuthFormStep` and `CheckEmailStep`, and the pieces they draw (`AuthField`, `AuthPasswordField`, `AuthTextAction`, `AuthSnackbarHost`), the `@Serializable` `AuthRoute`, `authRoutes` and `authEntries`, plus `ic_google.xml` in `res/drawable/`.

`justchill.android.feature`, plus two libraries of its own: `androidx-activity-compose` for the `BackHandler` that sends the system back through `AuthIntent.Back`, as the bar's does, and `androidx-material-icons-extended` for the mail and password-visibility glyphs.

## DI and navigation

- `authModule` exposes `AuthViewModel` and nothing else. `:androidApp`'s `wiring/AuthWiring.kt` `includes` it and binds six auth use cases, because a use case is not the feature's to own. `AuthRepository` and `GetSessionStatusUseCase` sit in `:androidApp`'s `supabaseModule` instead, since the backup cycle needs them too. The `SignOut` and `DeleteUserAccount` bindings are there for Profile, not for this module.
- `AuthRoutes.kt` holds `AuthRoute`, `@Serializable`, plus `authRoutes`, the registry `:androidApp`'s `RouteSerializationTest` unions. A new route lands in both or it is never round-tripped.
- `authEntries` takes only `NavHostBindings`: nothing navigates out of auth except `nav.pop()`. The door in is Profile's `onSignInClick: (AppNavigator) -> Unit`, supplied from `AppNavHost`, since one feature never imports another.

## Feature gotchas

- `GoogleSignInLauncher` and `GoogleSignInResult` are this module's contract; the Activity-backed `ActivityGoogleSignInLauncher` and the Credential Manager client stay in `:androidApp` (`core/auth/`), bound by `androidPlatformModule` (#105 story 34). The dependency runs app-to-feature and never back.
- `googleServerClientId` arrives as a `named("googleServerClientId")` string from `BuildConfig`. Blank when `supabase.properties` is absent: `submitWithGoogle` short-circuits and `showGoogleSignIn` hides the button, so the launcher is never reached.
- `ic_google.xml` is drawn with `Image`, not `Icon`: Google's branding requires the multicolor G untinted.
- The resend link has two flags. `isResending` covers the network call only; `canResend` covers the 30-second cooldown that follows a success. A failed resend leaves `canResend` true.
- Whether the password is shown lives in `remember`, never in `UiState` or `rememberSaveable`: a recreated screen hides it again (`AuthFormStepTest`).
- `AuthScreen` owns its `SnackbarHostState`, and `AuthSnackbarHost` takes room in the layout: above the button on the form, at the bottom on "Revisa tu correo". The shell's host would cover the button (`AuthErrorPlacementTest`).
- Compose offers a pair for saving whenever its fields leave the screen, so going back from the form, by the bar or the system back, cancels the autofill session first, and so does a Google sign-in. A refusal does not, or a corrected retry would not be saved. A mode change restarts the session only with no password typed (`AuthSavedPasswordTest`).

## Testing

`./gradlew :feature:auth:testDebugUnitTest`. `AuthViewModelTest` uses MockK with `MainDispatcherRule` from `:core:testing` and drives the cooldown with `advanceTimeBy`. `AuthFormStepTest`, `AuthFieldLabelTest`, `AuthFieldKeyboardTest`, `AuthErrorPlacementTest` and `AuthSavedPasswordTest` compose on Robolectric with `:feature:loan`'s `## Composition tests` recipe. Leaving mid-request is `:androidApp`'s `LeavingSignInTest`, because it needs the nav host.
