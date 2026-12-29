package com.emm.justchill.feature.auth

import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.ResendConfirmationEmailUseCase
import com.emm.justchill.core.domain.auth.SignInUseCase
import com.emm.justchill.core.domain.auth.SignInWithGoogleUseCase
import com.emm.justchill.core.domain.auth.SignUpResult
import com.emm.justchill.core.domain.auth.SignUpUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.testing.MainDispatcherRule
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val signIn = mockk<SignInUseCase>(relaxed = true)
    private val signUp = mockk<SignUpUseCase>(relaxed = true)
    private val signInWithGoogle = mockk<SignInWithGoogleUseCase>(relaxed = true)
    private val resendConfirmationEmail = mockk<ResendConfirmationEmailUseCase>(relaxed = true)
    private val googleSignInLauncher = mockk<GoogleSignInLauncher>(relaxed = true)

    private fun buildViewModel(googleClientId: String = "test-client-id") = AuthViewModel(
        signIn = signIn,
        signUp = signUp,
        signInWithGoogle = signInWithGoogle,
        resendConfirmationEmail = resendConfirmationEmail,
        googleServerClientId = googleClientId,
        googleSignInLauncher = googleSignInLauncher,
    )

    private fun TestScope.navigateToCheckEmail(vm: AuthViewModel) {
        coEvery { signUp.invoke(any(), any()) } returns SignUpResult.ConfirmationPending
        vm.onIntent(AuthIntent.ToggleMode)
        vm.onIntent(AuthIntent.EmailChanged("user@example.com"))
        vm.onIntent(AuthIntent.PasswordChanged("pass1234"))
        vm.onIntent(AuthIntent.Submit("user@example.com", "pass1234"))
        advanceUntilIdle()
    }

    private val submitEmpty = AuthIntent.Submit(email = "", password = "")

    private fun validation(code: ValidationCode): DomainException.ValidationError =
        DomainException.ValidationError("refused", code)

    private fun TestScope.submitRefusedBy(
        vm: AuthViewModel,
        error: DomainException,
        submit: AuthIntent.Submit = submitEmpty,
    ): List<AuthEffect> {
        coEvery { signIn.invoke(any(), any()) } throws error
        coEvery { signUp.invoke(any(), any()) } throws error
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }
        vm.onIntent(submit)
        advanceUntilIdle()
        job.cancel()
        return effects
    }

    private class Recording(val forms: List<AuthUiState.Form>, val effects: List<AuthEffect>) {
        val fieldErrors: List<Pair<String?, String?>>
            get() = forms.map { it.emailError to it.passwordError }
    }

    private fun TestScope.record(vm: AuthViewModel, intent: AuthIntent): Recording {
        val forms: MutableList<AuthUiState.Form> = mutableListOf()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val stateJob: Job = launch { vm.state.collect { forms.add(assertIs<AuthUiState.Form>(it)) } }
        val effectJob: Job = launch { vm.effect.collect { effects.add(it) } }
        runCurrent()
        vm.onIntent(intent)
        advanceUntilIdle()
        stateJob.cancel()
        effectJob.cancel()
        return Recording(forms, effects)
    }

    private fun TestScope.recordForms(vm: AuthViewModel, intent: AuthIntent): List<AuthUiState.Form> =
        record(vm, intent).forms

    private fun TestScope.assertFieldRefusal(
        code: ValidationCode,
        refusedField: (AuthUiState.Form) -> String?,
        otherField: (AuthUiState.Form) -> String?,
    ) {
        val vm: AuthViewModel = buildViewModel()

        val effects: List<AuthEffect> = submitRefusedBy(vm, validation(code))

        val form: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals(code.toUserMessage(), refusedField(form))
        assertNull(otherField(form))
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `an invalid email lands under the email field with no effect`() = runTest(testDispatcher) {
        assertFieldRefusal(ValidationCode.EmailInvalid, { it.emailError }, { it.passwordError })
    }

    @Test
    fun `a missing password lands under the password field with no effect`() = runTest(testDispatcher) {
        assertFieldRefusal(ValidationCode.PasswordRequired, { it.passwordError }, { it.emailError })
    }

    @Test
    fun `a too short password lands under the password field with no effect`() = runTest(testDispatcher) {
        assertFieldRefusal(ValidationCode.PasswordTooShort, { it.passwordError }, { it.emailError })
    }

    @Test
    fun `a too weak password lands under the password field with no effect`() = runTest(testDispatcher) {
        assertFieldRefusal(ValidationCode.PasswordTooWeak, { it.passwordError }, { it.emailError })
    }

    @Test
    fun `a refusal naming no field is said at the submit button`() = runTest(testDispatcher) {
        val refusals: List<DomainException> = listOf(
            DomainException.NetworkUnavailable(RuntimeException("no net")),
            validation(ValidationCode.TooManyAttempts),
        )

        refusals.forEach { refusal: DomainException ->
            val vm: AuthViewModel = buildViewModel()

            submitRefusedBy(vm, refusal)

            val form: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
            assertEquals(AuthFailure(AuthFailurePlace.SubmitButton, refusal.toUserMessage()), form.failure)
        }
    }

    @Test
    fun `a pair that does not match is said under the password`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()

        submitRefusedBy(vm, validation(ValidationCode.CredentialsMismatch))

        val form: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals("El correo o la contraseña no coinciden", form.passwordError)
    }

    private fun serverRefusals(): List<DomainException> = listOf(
        DomainException.RemoteRejected("rejected", statusCode = 422, cause = RuntimeException("boom")),
        DomainException.Unauthorized("no session"),
    )

    private fun TestScope.failureOf(vm: AuthViewModel, refusal: DomainException): AuthFailure? {
        submitRefusedBy(vm, refusal)
        return assertIs<AuthUiState.Form>(vm.state.value).failure
    }

    @Test
    fun `a sign-in the server refuses without saying why never blames the pair`() = runTest(testDispatcher) {
        serverRefusals().forEach { refusal: DomainException ->
            assertEquals(
                AuthFailure(AuthFailurePlace.SubmitButton, "No pudimos entrar. Intenta de nuevo en un momento"),
                failureOf(buildViewModel(), refusal),
            )
        }
    }

    @Test
    fun `a refused sign-up never says that the address has an account`() = runTest(testDispatcher) {
        serverRefusals().forEach { refusal: DomainException ->
            val vm: AuthViewModel = buildViewModel()
            vm.onIntent(AuthIntent.ToggleMode)

            assertEquals(
                AuthFailure(
                    AuthFailurePlace.SubmitButton,
                    "No pudimos crear tu cuenta. Si ya tienes una, entra. Si no, intenta en un momento",
                ),
                failureOf(vm, refusal),
            )
        }
    }

    @Test
    fun `details the server finds invalid ask to look at both fields`() = runTest(testDispatcher) {
        assertEquals(
            AuthFailure(
                AuthFailurePlace.SubmitButton,
                "Revisa el correo y la contraseña. Uno de los dos no es válido",
            ),
            failureOf(buildViewModel(), validation(ValidationCode.Unspecified)),
        )
    }

    @Test
    fun `an address not confirmed yet opens Revisa tu correo for it`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()

        submitRefusedBy(
            vm,
            validation(ValidationCode.EmailNotConfirmed),
            AuthIntent.Submit(" user@example.com ", "pass1234"),
        )

        val waiting: AuthUiState.CheckEmail = assertIs<AuthUiState.CheckEmail>(vm.state.value)
        assertEquals("user@example.com", waiting.email)
        assertTrue(waiting.canResend)
        assertEquals(
            "Falta confirmar tu cuenta. Abre el enlace que te mandamos a user@example.com. " +
                "Después vuelve aquí y entra.",
            waiting.explanation,
        )
    }

    @Test
    fun `typing in either field clears a pair that does not match`() = runTest(testDispatcher) {
        listOf(AuthIntent.EmailChanged("u"), AuthIntent.PasswordChanged("p")).forEach { typing: AuthIntent ->
            val vm: AuthViewModel = buildViewModel()
            submitRefusedBy(vm, validation(ValidationCode.CredentialsMismatch))

            val forms: List<AuthUiState.Form> = recordForms(vm, typing)

            assertEquals(listOf("El correo o la contraseña no coinciden", null), forms.map { it.passwordError })
        }
    }

    @Test
    fun `typing keeps a failure that no field caused`() = runTest(testDispatcher) {
        val offline: DomainException = DomainException.NetworkUnavailable(RuntimeException("no net"))
        val vm: AuthViewModel = buildViewModel()
        submitRefusedBy(vm, offline)

        vm.onIntent(AuthIntent.PasswordChanged("p"))

        val form: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals(offline.toUserMessage(), form.submitFailure)
    }

    @Test
    fun `the same failure twice counts twice`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        val offline: DomainException = DomainException.NetworkUnavailable(RuntimeException("no net"))

        submitRefusedBy(vm, offline)
        val firstCount: Int = assertIs<AuthUiState.Form>(vm.state.value).failureCount
        submitRefusedBy(vm, offline)

        assertEquals(listOf(1, 2), listOf(firstCount, assertIs<AuthUiState.Form>(vm.state.value).failureCount))
    }

    @Test
    fun `a new try clears the last failure before it answers`() = runTest(testDispatcher) {
        listOf(submitEmpty, AuthIntent.GoogleSignInClicked).forEach { retry: AuthIntent ->
            val vm: AuthViewModel = buildViewModel()
            submitRefusedBy(vm, DomainException.NetworkUnavailable(RuntimeException("no net")))
            coEvery { signIn.invoke(any(), any()) } coAnswers { awaitCancellation() }
            coEvery { googleSignInLauncher.signIn(any()) } coAnswers { awaitCancellation() }

            vm.onIntent(retry)
            runCurrent()

            val form: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
            assertFalse(form.isIdle)
            assertNull(form.failure)
        }
    }

    @Test
    fun `typing in the email clears its error`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        submitRefusedBy(vm, validation(ValidationCode.EmailInvalid))

        val forms: List<AuthUiState.Form> = recordForms(vm, AuthIntent.EmailChanged("u"))

        assertEquals(listOf(ValidationCode.EmailInvalid.toUserMessage(), null), forms.map { it.emailError })
    }

    @Test
    fun `typing in the password clears its error`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        submitRefusedBy(vm, validation(ValidationCode.PasswordTooShort))

        val forms: List<AuthUiState.Form> = recordForms(vm, AuthIntent.PasswordChanged("p"))

        assertEquals(listOf(ValidationCode.PasswordTooShort.toUserMessage(), null), forms.map { it.passwordError })
    }

    @Test
    fun `toggling the mode clears the email error`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        submitRefusedBy(vm, validation(ValidationCode.EmailInvalid))

        val forms: List<AuthUiState.Form> = recordForms(vm, AuthIntent.ToggleMode)

        assertEquals(
            listOf(ValidationCode.EmailInvalid.toUserMessage() to null, null to null),
            forms.map { it.emailError to it.passwordError },
        )
    }

    @Test
    fun `toggling the mode clears the password error`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        submitRefusedBy(vm, validation(ValidationCode.PasswordRequired))

        val forms: List<AuthUiState.Form> = recordForms(vm, AuthIntent.ToggleMode)

        assertEquals(
            listOf(null to ValidationCode.PasswordRequired.toUserMessage(), null to null),
            forms.map { it.emailError to it.passwordError },
        )
    }

    @Test
    fun `a submit refused on the email clears the stale password error`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        submitRefusedBy(vm, validation(ValidationCode.PasswordTooShort))
        coEvery { signIn.invoke(any(), any()) } throws validation(ValidationCode.EmailInvalid)

        val recording: Recording = record(vm, submitEmpty)

        assertEquals(
            listOf(
                null to ValidationCode.PasswordTooShort.toUserMessage(),
                null to null,
                ValidationCode.EmailInvalid.toUserMessage() to null,
            ),
            recording.fieldErrors,
        )
        assertTrue(recording.effects.isEmpty())
    }

    @Test
    fun `a submit refused on no field clears the stale email error`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        submitRefusedBy(vm, validation(ValidationCode.EmailInvalid))
        coEvery { signIn.invoke(any(), any()) } throws DomainException.NetworkUnavailable(RuntimeException("no net"))

        val recording: Recording = record(vm, submitEmpty)

        assertEquals(
            listOf(ValidationCode.EmailInvalid.toUserMessage() to null, null to null, null to null),
            recording.fieldErrors,
        )
        assertTrue(recording.effects.isEmpty())
    }

    @Test
    fun `a successful sign-in clears the stale email error`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        submitRefusedBy(vm, validation(ValidationCode.EmailInvalid))
        coEvery { signIn.invoke(any(), any()) } returns AuthUser("uid1", "user@example.com")

        val recording: Recording = record(vm, submitEmpty)

        assertEquals(
            listOf(ValidationCode.EmailInvalid.toUserMessage() to null, null to null, null to null),
            recording.fieldErrors,
        )
        assertEquals(listOf<AuthEffect>(AuthEffect.NavigateBack), recording.effects)
    }

    @Test
    fun `sign-in submit happy path emits NavigateBack`() = runTest(testDispatcher) {
        coEvery { signIn.invoke(any(), any()) } returns AuthUser("uid1", "user@example.com")

        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AuthIntent.EmailChanged("user@example.com"))
        vm.onIntent(AuthIntent.PasswordChanged("pass1234"))
        vm.onIntent(AuthIntent.Submit("user@example.com", "pass1234"))
        advanceUntilIdle()

        assertTrue(effects.any { it is AuthEffect.NavigateBack })
        val formState: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals(Submitting.None, formState.submitting)

        job.cancel()
    }

    @Test
    fun `a refused sign-in can be tried again`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()

        submitRefusedBy(vm, validation(ValidationCode.CredentialsMismatch))

        assertEquals(Submitting.None, assertIs<AuthUiState.Form>(vm.state.value).submitting)
    }

    @Test
    fun `signUp ConfirmationPending transitions to CheckEmail with trimmed email`() = runTest(testDispatcher) {
        coEvery { signUp.invoke(any(), any()) } returns SignUpResult.ConfirmationPending

        val vm: AuthViewModel = buildViewModel()
        vm.onIntent(AuthIntent.EmailChanged("  user@example.com  "))
        vm.onIntent(AuthIntent.PasswordChanged("password123"))
        vm.onIntent(AuthIntent.ToggleMode)
        vm.onIntent(AuthIntent.Submit("  user@example.com  ", "password123"))
        advanceUntilIdle()

        val checkEmailState: AuthUiState.CheckEmail = assertIs<AuthUiState.CheckEmail>(vm.state.value)
        assertEquals("user@example.com", checkEmailState.email)
    }

    @Test
    fun `signUp ConfirmationPending does not emit NavigateBack`() = runTest(testDispatcher) {
        coEvery { signUp.invoke(any(), any()) } returns SignUpResult.ConfirmationPending

        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AuthIntent.ToggleMode)
        vm.onIntent(AuthIntent.EmailChanged("user@example.com"))
        vm.onIntent(AuthIntent.PasswordChanged("pass1234"))
        vm.onIntent(AuthIntent.Submit("user@example.com", "pass1234"))
        advanceUntilIdle()

        assertFalse(effects.any { it is AuthEffect.NavigateBack })

        job.cancel()
    }

    @Test
    fun `signUp SignedIn emits NavigateBack`() = runTest(testDispatcher) {
        coEvery { signUp.invoke(any(), any()) } returns
            SignUpResult.SignedIn(AuthUser("uid1", "user@example.com"))

        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AuthIntent.ToggleMode)
        vm.onIntent(AuthIntent.EmailChanged("user@example.com"))
        vm.onIntent(AuthIntent.PasswordChanged("pass1234"))
        vm.onIntent(AuthIntent.Submit("user@example.com", "pass1234"))
        advanceUntilIdle()

        assertTrue(effects.any { it is AuthEffect.NavigateBack })
        assertIs<AuthUiState.Form>(vm.state.value)

        job.cancel()
    }

    @Test
    fun `Submit while in CheckEmail is a no-op`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)

        assertIs<AuthUiState.CheckEmail>(vm.state.value)

        coEvery { signIn.invoke(any(), any()) } returns AuthUser("uid1", "u@e.com")
        coEvery { signUp.invoke(any(), any()) } returns SignUpResult.ConfirmationPending

        vm.onIntent(submitEmpty)
        advanceUntilIdle()

        assertIs<AuthUiState.CheckEmail>(vm.state.value)
        coVerify(exactly = 0) { signIn.invoke(any(), any()) }
        coVerify(exactly = 1) { signUp.invoke(any(), any()) }
    }

    @Test
    fun `ResendEmail while in Form is a no-op`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        assertIs<AuthUiState.Form>(vm.state.value)

        vm.onIntent(AuthIntent.ResendEmail)
        advanceUntilIdle()

        coVerify(exactly = 0) { resendConfirmationEmail.invoke(any()) }
        assertIs<AuthUiState.Form>(vm.state.value)
    }

    @Test
    fun `Back while CheckEmail opens the sign-in with the email typed`() = runTest(
        testDispatcher,
    ) {
        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)

        assertIs<AuthUiState.CheckEmail>(vm.state.value)

        vm.onIntent(AuthIntent.Back)
        advanceUntilIdle()

        val formState: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals(AuthMode.SignIn, formState.mode)
        assertEquals("user@example.com", formState.email)
        assertEquals("", formState.password)
    }

    @Test
    fun `Back while CheckEmail does not emit NavigateBack`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        navigateToCheckEmail(vm)
        vm.onIntent(AuthIntent.Back)
        advanceUntilIdle()

        assertFalse(effects.any { it is AuthEffect.NavigateBack })

        job.cancel()
    }

    @Test
    fun `Back while Form emits NavigateBack`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AuthIntent.Back)
        advanceUntilIdle()

        assertTrue(effects.any { it is AuthEffect.NavigateBack })

        job.cancel()
    }

    @Test
    fun `BackToSignIn opens the sign-in with the email typed`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)

        vm.onIntent(AuthIntent.BackToSignIn)
        advanceUntilIdle()

        val formState: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals(AuthMode.SignIn, formState.mode)
        assertEquals("user@example.com", formState.email)
        assertEquals("", formState.password)
    }

    @Test
    fun `Google Success calls signInWithGoogle and emits NavigateBack, isSubmitting false at end`() = runTest(
        testDispatcher,
    ) {
        coEvery { googleSignInLauncher.signIn(any()) } returns
            GoogleSignInResult.Success(idToken = "token", rawNonce = "nonce")
        coEvery { signInWithGoogle.invoke(any(), any()) } returns AuthUser("uid1", "g@g.com")

        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AuthIntent.GoogleSignInClicked)
        advanceUntilIdle()

        coVerify(exactly = 1) { signInWithGoogle.invoke("token", "nonce") }
        assertTrue(effects.any { it is AuthEffect.NavigateBack })
        val formState: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals(Submitting.None, formState.submitting)

        job.cancel()
    }

    @Test
    fun `Google Cancelled produces no effect and submitting is None`() = runTest(testDispatcher) {
        coEvery { googleSignInLauncher.signIn(any()) } returns GoogleSignInResult.Cancelled

        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AuthIntent.GoogleSignInClicked)
        advanceUntilIdle()

        assertTrue(effects.isEmpty())
        val formState: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals(Submitting.None, formState.submitting)

        job.cancel()
    }

    private fun TestScope.googleFailureAfter(vm: AuthViewModel): String? {
        vm.onIntent(AuthIntent.GoogleSignInClicked)
        advanceUntilIdle()
        return assertIs<AuthUiState.Form>(vm.state.value).googleFailure
    }

    @Test
    fun `a phone with no Google account is said at the Google button`() = runTest(testDispatcher) {
        coEvery { googleSignInLauncher.signIn(any()) } returns GoogleSignInResult.NoCredentials

        assertEquals(
            "No encontramos una cuenta de Google en este teléfono. Agrega una en sus ajustes o usa tu correo",
            googleFailureAfter(buildViewModel()),
        )
    }

    @Test
    fun `a failed Google sign-in is said at the Google button`() = runTest(testDispatcher) {
        coEvery { googleSignInLauncher.signIn(any()) } returns GoogleSignInResult.Failure(RuntimeException("crash"))

        assertEquals(AuthMessage.GoogleSignInFailed.text, googleFailureAfter(buildViewModel()))
    }

    @Test
    fun `a Google account the server refuses never blames the pair`() = runTest(testDispatcher) {
        coEvery { googleSignInLauncher.signIn(any()) } returns
            GoogleSignInResult.Success(idToken = "token", rawNonce = "nonce")
        val refusals: List<DomainException> =
            serverRefusals() + validation(ValidationCode.CredentialsMismatch) + validation(ValidationCode.Unspecified)

        refusals.forEach { refusal: DomainException ->
            coEvery { signInWithGoogle.invoke(any(), any()) } throws refusal

            assertEquals("No pudimos entrar con Google. Intenta de nuevo", googleFailureAfter(buildViewModel()))
        }
    }

    @Test
    fun `too many Google sign-ins ask to wait`() = runTest(testDispatcher) {
        coEvery { googleSignInLauncher.signIn(any()) } returns
            GoogleSignInResult.Success(idToken = "token", rawNonce = "nonce")
        coEvery { signInWithGoogle.invoke(any(), any()) } throws validation(ValidationCode.TooManyAttempts)

        assertEquals(ValidationCode.TooManyAttempts.toUserMessage(), googleFailureAfter(buildViewModel()))
    }

    @Test
    fun `a Google sign-in with no connection says so at the Google button`() = runTest(testDispatcher) {
        val offline: DomainException = DomainException.NetworkUnavailable(RuntimeException("no net"))
        coEvery { googleSignInLauncher.signIn(any()) } returns
            GoogleSignInResult.Success(idToken = "token", rawNonce = "nonce")
        coEvery { signInWithGoogle.invoke(any(), any()) } throws offline

        assertEquals(offline.toUserMessage(), googleFailureAfter(buildViewModel()))
    }

    @Test
    fun `a build with no Google client fails without calling the launcher`() = runTest(testDispatcher) {
        val failure: String? = googleFailureAfter(buildViewModel(googleClientId = ""))

        assertEquals(AuthMessage.GoogleSignInFailed.text, failure)
        coVerify(exactly = 0) { googleSignInLauncher.signIn(any()) }
    }

    @Test
    fun `GoogleSignInClicked while already submitting calls launcher exactly once`() = runTest(testDispatcher) {
        coEvery { googleSignInLauncher.signIn(any()) } returns GoogleSignInResult.Cancelled

        val vm: AuthViewModel = buildViewModel()

        vm.onIntent(AuthIntent.GoogleSignInClicked)
        vm.onIntent(AuthIntent.GoogleSignInClicked)
        advanceUntilIdle()

        coVerify(exactly = 1) { googleSignInLauncher.signIn(any()) }
    }

    @Test
    fun `a submit asks for nothing while any request runs`() = runTest(testDispatcher) {
        listOf(submitEmpty, AuthIntent.GoogleSignInClicked).forEach { running: AuthIntent ->
            clearMocks(signIn, googleSignInLauncher)
            coEvery { signIn.invoke(any(), any()) } coAnswers { awaitCancellation() }
            coEvery { googleSignInLauncher.signIn(any()) } coAnswers { awaitCancellation() }
            val vm: AuthViewModel = buildViewModel()
            vm.onIntent(running)
            runCurrent()
            clearMocks(signIn, answers = false)

            vm.onIntent(submitEmpty)
            runCurrent()

            coVerify(exactly = 0) { signIn.invoke(any(), any()) }
        }
    }

    @Test
    fun `a resend asks for the address that signed up`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)

        vm.onIntent(AuthIntent.ResendEmail)
        advanceUntilIdle()

        coVerify(exactly = 1) { resendConfirmationEmail.invoke("user@example.com") }
    }

    private fun TestScope.resendRefusedBy(vm: AuthViewModel, error: DomainException): AuthUiState.CheckEmail {
        coEvery { resendConfirmationEmail.invoke(any()) } throws error
        vm.onIntent(AuthIntent.ResendEmail)
        advanceUntilIdle()
        return assertIs<AuthUiState.CheckEmail>(vm.state.value)
    }

    @Test
    fun `a failed resend says why`() = runTest(testDispatcher) {
        val offline: DomainException = DomainException.NetworkUnavailable(RuntimeException("no net"))
        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)

        val refused: AuthUiState.CheckEmail = resendRefusedBy(vm, offline)

        assertEquals(offline.toUserMessage(), refused.resendFailure)
        assertFalse(refused.isResending)
    }

    @Test
    fun `a resend the server refuses says the link was not sent`() = runTest(testDispatcher) {
        (serverRefusals() + validation(ValidationCode.Unspecified)).forEach { refusal: DomainException ->
            val vm: AuthViewModel = buildViewModel()
            navigateToCheckEmail(vm)

            assertEquals(
                "No pudimos mandar el enlace. Intenta de nuevo en un momento",
                resendRefusedBy(vm, refusal).resendFailure,
            )
        }
    }

    private fun TestScope.openCheckEmailFor(vm: AuthViewModel, email: String) {
        coEvery { signIn.invoke(any(), any()) } throws validation(ValidationCode.EmailNotConfirmed)
        vm.onIntent(AuthIntent.Submit(email, "pass1234"))
        runCurrent()
        assertEquals(email, assertIs<AuthUiState.CheckEmail>(vm.state.value).email)
    }

    private fun TestScope.nextAddressAfterSlowResend(
        leaving: AuthIntent,
        answer: suspend (CompletableDeferred<Unit>) -> Unit,
    ): Pair<AuthUiState, AuthUiState> {
        val slowAnswer: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { resendConfirmationEmail.invoke("first@example.com") } coAnswers { answer(slowAnswer) }
        val vm: AuthViewModel = buildViewModel()
        openCheckEmailFor(vm, "first@example.com")
        vm.onIntent(AuthIntent.ResendEmail)
        runCurrent()
        assertTrue(assertIs<AuthUiState.CheckEmail>(vm.state.value).isResending)
        vm.onIntent(leaving)
        openCheckEmailFor(vm, "second@example.com")
        coEvery { resendConfirmationEmail.invoke("second@example.com") } coAnswers { awaitCancellation() }
        vm.onIntent(AuthIntent.ResendEmail)
        runCurrent()
        val before: AuthUiState = vm.state.value

        slowAnswer.complete(Unit)
        runCurrent()

        return before to vm.state.value
    }

    @Test
    fun `a slow resend for one address says nothing on the next one`() = runTest(testDispatcher) {
        listOf(AuthIntent.Back, AuthIntent.BackToSignIn).forEach { leaving: AuthIntent ->
            val [before: AuthUiState, after: AuthUiState] = nextAddressAfterSlowResend(leaving) { it.await() }

            assertTrue(assertIs<AuthUiState.CheckEmail>(before).isResending)
            assertEquals(before, after)
        }
    }

    @Test
    fun `a slow resend that fails says nothing on the next address`() = runTest(testDispatcher) {
        val [before: AuthUiState, after: AuthUiState] = nextAddressAfterSlowResend(AuthIntent.Back) { slowAnswer ->
            slowAnswer.await()
            throw DomainException.NetworkUnavailable(RuntimeException("no net"))
        }

        assertTrue(assertIs<AuthUiState.CheckEmail>(before).isResending)
        assertEquals(before, after)
    }

    @Test
    fun `the wait of one address does not end on the next one`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        openCheckEmailFor(vm, "first@example.com")
        vm.onIntent(AuthIntent.ResendEmail)
        advanceTimeBy(20_000L)
        vm.onIntent(AuthIntent.Back)
        openCheckEmailFor(vm, "second@example.com")
        vm.onIntent(AuthIntent.ResendEmail)
        runCurrent()

        advanceTimeBy(15_000L)

        assertFalse(assertIs<AuthUiState.CheckEmail>(vm.state.value).canResend)
    }

    @Test
    fun `a double tap on the resend sends one email`() = runTest(testDispatcher) {
        coEvery { resendConfirmationEmail.invoke(any()) } coAnswers { awaitCancellation() }
        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)

        repeat(2) { vm.onIntent(AuthIntent.ResendEmail) }
        runCurrent()

        coVerify(exactly = 1) { resendConfirmationEmail.invoke(any()) }
    }

    private fun TestScope.leaveBeforeTheAnswer(mode: AuthMode): Pair<AuthUiState, List<AuthEffect>> {
        val slowAnswer: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { signIn.invoke(any(), any()) } coAnswers {
            slowAnswer.await()
            AuthUser("uid1", "user@example.com")
        }
        coEvery { signUp.invoke(any(), any()) } coAnswers {
            slowAnswer.await()
            SignUpResult.ConfirmationPending
        }
        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val effectJob: Job = launch { vm.effect.collect { effects.add(it) } }
        if (mode == AuthMode.SignUp) vm.onIntent(AuthIntent.ToggleMode)
        vm.onIntent(submitEmpty)
        runCurrent()
        assertFalse(assertIs<AuthUiState.Form>(vm.state.value).isIdle)
        vm.onIntent(AuthIntent.Back)
        runCurrent()

        slowAnswer.complete(Unit)
        advanceUntilIdle()

        effectJob.cancel()
        return vm.state.value to effects
    }

    @Test
    fun `a request that ends after the page was left changes nothing`() = runTest(testDispatcher) {
        AuthMode.entries.forEach { mode: AuthMode ->
            val [state: AuthUiState, effects: List<AuthEffect>] = leaveBeforeTheAnswer(mode)

            assertIs<AuthUiState.Form>(state)
            assertEquals(listOf<AuthEffect>(AuthEffect.NavigateBack), effects)
        }
    }

    @Test
    fun `the same failed resend twice counts twice`() = runTest(testDispatcher) {
        val offline: DomainException = DomainException.NetworkUnavailable(RuntimeException("no net"))
        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)

        val counts: List<Int> = List(2) { resendRefusedBy(vm, offline).failureCount }

        assertEquals(listOf(1, 2), counts)
    }

    @Test
    fun `a new resend clears the last failure before it answers`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)
        resendRefusedBy(vm, DomainException.NetworkUnavailable(RuntimeException("no net")))
        coEvery { resendConfirmationEmail.invoke(any()) } coAnswers { awaitCancellation() }

        vm.onIntent(AuthIntent.ResendEmail)
        runCurrent()

        val resending: AuthUiState.CheckEmail = assertIs<AuthUiState.CheckEmail>(vm.state.value)
        assertTrue(resending.isResending)
        assertNull(resending.resendFailure)
    }

    @Test
    fun `ResendEmail sets isResending true during call then resets`() = runTest(testDispatcher) {
        coEvery { resendConfirmationEmail.invoke(any()) } returns Unit

        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)

        vm.onIntent(AuthIntent.ResendEmail)
        val checkStateDuring: AuthUiState.CheckEmail? = vm.state.value as? AuthUiState.CheckEmail
        assertTrue(checkStateDuring?.isResending == true)

        advanceUntilIdle()

        val checkStateAfter: AuthUiState.CheckEmail = assertIs<AuthUiState.CheckEmail>(vm.state.value)
        assertFalse(checkStateAfter.isResending)
    }

    @Test
    fun `ResendEmail success sets canResend false during cooldown`() = runTest(testDispatcher) {
        coEvery { resendConfirmationEmail.invoke(any()) } returns Unit

        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)
        vm.onIntent(AuthIntent.ResendEmail)
        advanceTimeBy(100L)

        val checkState: AuthUiState.CheckEmail = assertIs<AuthUiState.CheckEmail>(vm.state.value)
        assertFalse(checkState.canResend)
    }

    @Test
    fun `isResending resets as soon as the send completes, not after the cooldown`() = runTest(testDispatcher) {
        coEvery { resendConfirmationEmail.invoke(any()) } returns Unit

        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)
        vm.onIntent(AuthIntent.ResendEmail)
        advanceTimeBy(100L)

        val checkState: AuthUiState.CheckEmail = assertIs<AuthUiState.CheckEmail>(vm.state.value)
        assertFalse(checkState.isResending)
        assertFalse(checkState.canResend)
    }

    @Test
    fun `canResend becomes true after cooldown elapses`() = runTest(testDispatcher) {
        coEvery { resendConfirmationEmail.invoke(any()) } returns Unit

        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)
        vm.onIntent(AuthIntent.ResendEmail)
        advanceTimeBy(100L)
        assertFalse(assertIs<AuthUiState.CheckEmail>(vm.state.value).canResend)

        advanceTimeBy(30_001L)

        assertTrue(assertIs<AuthUiState.CheckEmail>(vm.state.value).canResend)
    }

    @Test
    fun `ResendEmail intent while canResend is false is a no-op`() = runTest(testDispatcher) {
        coEvery { resendConfirmationEmail.invoke(any()) } returns Unit

        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)

        vm.onIntent(AuthIntent.ResendEmail)
        advanceTimeBy(100L)
        assertFalse(assertIs<AuthUiState.CheckEmail>(vm.state.value).canResend)

        vm.onIntent(AuthIntent.ResendEmail)
        advanceTimeBy(100L)

        coVerify(exactly = 1) { resendConfirmationEmail.invoke(any()) }
    }

    @Test
    fun `ResendEmail error leaves canResend true`() = runTest(testDispatcher) {
        val error = DomainException.NetworkUnavailable(RuntimeException("no net"))
        coEvery { resendConfirmationEmail.invoke(any()) } throws error

        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)
        vm.onIntent(AuthIntent.ResendEmail)
        advanceUntilIdle()

        val checkState: AuthUiState.CheckEmail = assertIs<AuthUiState.CheckEmail>(vm.state.value)
        assertTrue(checkState.canResend)
    }
}
