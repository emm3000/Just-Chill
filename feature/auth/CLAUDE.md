# :feature:auth — CLAUDE.md

Sign-in and sign-up for the snapshot-backup account (ADR 009): the email/password form, the Google button, and the "revisa tu correo" step, after a sign-up that needs confirmation or a sign-in with an address never confirmed. One package, `com.emm.justchill.feature.auth`, in one source set: `AuthViewModel` with its `UiState` / `Intent` / `Effect`, `authModule`, the `GoogleSignInLauncher` port with `GoogleSignInResult`, `AuthScreen` with its two steps, `AuthFormStep` and `CheckEmailStep`, the fields they draw (`AuthEmailField`, `AuthPasswordField`), `BroughtIntoViewOnFailure`, `CheckEmailReason`, `AuthFailure` with its `AuthFailurePlace`, `DomainExceptionToAuthFailure` and `AuthMessage`, the `@Serializable` `AuthRoute`, `authRoutes` and `authEntries`, plus `ic_google.xml` in `res/drawable/`.

`justchill.android.feature`, plus two libraries of its own: `androidx-activity-compose` for the `BackHandler` that sends the system back through `AuthIntent.Back`, as the page's arrow does, and `androidx-material-icons-extended` for the password-visibility glyphs.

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
- A failure is state, never an effect: one at a button stays until the next try or a change between signing in and signing up, one under a field goes when the field is typed in. On the form `AuthFailurePlace` says beside which control it is drawn; a failed resend is `CheckEmail.resendFailure`. The submit button is fixed at the bottom, so its line goes above it; Google and the resend sit in the page, so theirs go under them (`AuthErrorPlacementTest`, `CheckEmailStepTest`).
- A sign-in with an unconfirmed address opens `CheckEmail` with `CheckEmailReason.SignInUnconfirmed`: the server says it only once the password is right, so it tells nobody else about the account.
- No text may say that an address already has an account; a refused sign-up reads like any other failure. That it was refused still tells, until the server has both `enable_confirmations` on, under `[auth.email]` and under `[auth.sms]`.
- `Submit` carries both texts, as the fields show them (ADR 032). A text told again with no change keeps its error. A state or an intent that holds the email or the password leaves them out of its `toString` (`AuthPrivateTextTest`).
- The `ScreenHeader` of each step scrolls with its page: fixed, it takes the room of the focused field and of the failure when the keyboard is open (`AuthErrorPlacementTest`).
- Each step owns its request, and leaving the step cancels it: a cancelled resend writes nothing on the form.
- `:core:ui`'s `ignoreDoubleTapAcrossPages`, given the step (signing in, signing up or the email), drops the second tap of a double tap when the first one changed it, or it would press what the new step draws in that place.
- Compose offers a pair for saving whenever its fields leave the screen, so going back from the form, by the arrow or the system back, cancels the autofill session first, and so does a Google sign-in. A refusal does not, or a corrected retry would not be saved. A mode change restarts the session only with no password typed (`AuthSavedPasswordTest`).

## Testing

`./gradlew :feature:auth:testDebugUnitTest`. `AuthViewModelTest` uses MockK with `MainDispatcherRule` from `:core:testing` and drives the cooldown with `advanceTimeBy`. `AuthFormStepTest`, `AuthFieldLabelTest`, `AuthFieldKeyboardTest`, `AuthErrorPlacementTest`, `AuthSavedPasswordTest`, `AuthTypingTest`, `AuthSavedStateTest`, `CheckEmailStepTest`, `DoubleTapAcrossStepsTest`, `WayBackOfTheSignInTest` and `AuthScreenFitTest` compose on Robolectric with `:feature:loan`'s `## Composition tests` recipe. A new state goes in `AuthScreenStates.kt`, which `AuthScreenFitTest` draws in both themes. Leaving mid-request and a double tap on the email button are `:androidApp`'s `LeavingSignInTest` and `EmailAppDoubleTapTest`, because they need the nav host.
