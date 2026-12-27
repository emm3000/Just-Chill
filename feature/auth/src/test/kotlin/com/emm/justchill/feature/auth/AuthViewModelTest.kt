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
        vm.onIntent(AuthIntent.Submit)
        advanceUntilIdle()
    }

    private fun validation(code: ValidationCode): DomainException.ValidationError =
        DomainException.ValidationError("refused", code)

    private fun TestScope.submitRefusedBy(vm: AuthViewModel, error: DomainException): List<AuthEffect> {
        coEvery { signIn.invoke(any(), any()) } throws error
        coEvery { signUp.invoke(any(), any()) } throws error
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }
        vm.onIntent(AuthIntent.Submit)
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
    fun `an already registered email lands under the email field with no effect`() = runTest(testDispatcher) {
        assertFieldRefusal(ValidationCode.EmailAlreadyRegistered, { it.emailError }, { it.passwordError })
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
    fun `refusals naming no field stay a ShowError and leave both fields clean`() = runTest(testDispatcher) {
        val refusals: List<DomainException> = listOf(
            DomainException.Unauthorized("Bad credentials"),
            DomainException.NetworkUnavailable(RuntimeException("no net")),
            DomainException.RemoteRejected("rejected", statusCode = 500, cause = RuntimeException("boom")),
            validation(ValidationCode.Unspecified),
        )

        refusals.forEach { refusal ->
            val vm: AuthViewModel = buildViewModel()

            val effects: List<AuthEffect> = submitRefusedBy(vm, refusal)

            assertEquals(listOf<AuthEffect>(AuthEffect.ShowError(refusal)), effects)
            val form: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
            assertNull(form.emailError)
            assertNull(form.passwordError)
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

        val recording: Recording = record(vm, AuthIntent.Submit)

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
    fun `a submit refused on no field clears the stale email error and shows one error`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        submitRefusedBy(vm, validation(ValidationCode.EmailInvalid))
        val unauthorized: DomainException.Unauthorized = DomainException.Unauthorized("Bad credentials")
        coEvery { signIn.invoke(any(), any()) } throws unauthorized

        val recording: Recording = record(vm, AuthIntent.Submit)

        assertEquals(
            listOf(ValidationCode.EmailInvalid.toUserMessage() to null, null to null, null to null),
            recording.fieldErrors,
        )
        assertEquals(listOf<AuthEffect>(AuthEffect.ShowError(unauthorized)), recording.effects)
    }

    @Test
    fun `a successful sign-in clears the stale email error`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        submitRefusedBy(vm, validation(ValidationCode.EmailInvalid))
        coEvery { signIn.invoke(any(), any()) } returns AuthUser("uid1", "user@example.com")

        val recording: Recording = record(vm, AuthIntent.Submit)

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
        vm.onIntent(AuthIntent.Submit)
        advanceUntilIdle()

        assertTrue(effects.any { it is AuthEffect.NavigateBack })
        val formState: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals(Submitting.None, formState.submitting)

        job.cancel()
    }

    @Test
    fun `sign-in submit error emits ShowError with DomainException`() = runTest(testDispatcher) {
        val error = DomainException.Unauthorized("Bad credentials")
        coEvery { signIn.invoke(any(), any()) } throws error

        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AuthIntent.EmailChanged("user@example.com"))
        vm.onIntent(AuthIntent.PasswordChanged("pass1234"))
        vm.onIntent(AuthIntent.Submit)
        advanceUntilIdle()

        val showError: AuthEffect.ShowError? = effects.filterIsInstance<AuthEffect.ShowError>().firstOrNull()
        assertIs<AuthEffect.ShowError>(showError)
        assertEquals(error, showError.error)
        val formState: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals(Submitting.None, formState.submitting)

        job.cancel()
    }

    @Test
    fun `signUp ConfirmationPending transitions to CheckEmail with trimmed email`() = runTest(testDispatcher) {
        coEvery { signUp.invoke(any(), any()) } returns SignUpResult.ConfirmationPending

        val vm: AuthViewModel = buildViewModel()
        vm.onIntent(AuthIntent.EmailChanged("  user@example.com  "))
        vm.onIntent(AuthIntent.PasswordChanged("password123"))
        vm.onIntent(AuthIntent.ToggleMode)
        vm.onIntent(AuthIntent.Submit)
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
        vm.onIntent(AuthIntent.Submit)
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
        vm.onIntent(AuthIntent.Submit)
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

        vm.onIntent(AuthIntent.Submit)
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
    fun `Back while CheckEmail transitions to fresh Form with SignIn mode and empty fields`() = runTest(
        testDispatcher,
    ) {
        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)

        assertIs<AuthUiState.CheckEmail>(vm.state.value)

        vm.onIntent(AuthIntent.Back)
        advanceUntilIdle()

        val formState: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals(AuthMode.SignIn, formState.mode)
        assertEquals("", formState.email)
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
    fun `BackToSignIn returns fresh Form with SignIn mode and empty fields`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel()
        navigateToCheckEmail(vm)

        vm.onIntent(AuthIntent.BackToSignIn)
        advanceUntilIdle()

        val formState: AuthUiState.Form = assertIs<AuthUiState.Form>(vm.state.value)
        assertEquals(AuthMode.SignIn, formState.mode)
        assertEquals("", formState.email)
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

    @Test
    fun `Google NoCredentials emits Notify GoogleAccountUnavailable`() = runTest(testDispatcher) {
        coEvery { googleSignInLauncher.signIn(any()) } returns GoogleSignInResult.NoCredentials

        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AuthIntent.GoogleSignInClicked)
        advanceUntilIdle()

        val notify: AuthEffect.Notify? = effects.filterIsInstance<AuthEffect.Notify>().firstOrNull()
        assertIs<AuthEffect.Notify>(notify)
        assertEquals(AuthMessage.GoogleAccountUnavailable, notify.message)

        job.cancel()
    }

    @Test
    fun `Google Failure emits Notify GoogleSignInFailed`() = runTest(testDispatcher) {
        coEvery { googleSignInLauncher.signIn(any()) } returns
            GoogleSignInResult.Failure(RuntimeException("crash"))

        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AuthIntent.GoogleSignInClicked)
        advanceUntilIdle()

        val notify: AuthEffect.Notify? = effects.filterIsInstance<AuthEffect.Notify>().firstOrNull()
        assertIs<AuthEffect.Notify>(notify)
        assertEquals(AuthMessage.GoogleSignInFailed, notify.message)

        job.cancel()
    }

    @Test
    fun `blank serverClientId emits Notify GoogleSignInFailed without calling launcher`() = runTest(testDispatcher) {
        val vm: AuthViewModel = buildViewModel(googleClientId = "")
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AuthIntent.GoogleSignInClicked)
        advanceUntilIdle()

        val notify: AuthEffect.Notify? = effects.filterIsInstance<AuthEffect.Notify>().firstOrNull()
        assertIs<AuthEffect.Notify>(notify)
        assertEquals(AuthMessage.GoogleSignInFailed, notify.message)
        coVerify(exactly = 0) { googleSignInLauncher.signIn(any()) }

        job.cancel()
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
        listOf(AuthIntent.Submit, AuthIntent.GoogleSignInClicked).forEach { running: AuthIntent ->
            clearMocks(signIn, googleSignInLauncher)
            coEvery { signIn.invoke(any(), any()) } coAnswers { awaitCancellation() }
            coEvery { googleSignInLauncher.signIn(any()) } coAnswers { awaitCancellation() }
            val vm: AuthViewModel = buildViewModel()
            vm.onIntent(running)
            runCurrent()
            clearMocks(signIn, answers = false)

            vm.onIntent(AuthIntent.Submit)
            runCurrent()

            coVerify(exactly = 0) { signIn.invoke(any(), any()) }
        }
    }

    @Test
    fun `ResendEmail happy path emits Notify ConfirmationLinkResent and resets isResending`() = runTest(
        testDispatcher,
    ) {
        coEvery { resendConfirmationEmail.invoke(any()) } returns Unit

        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        navigateToCheckEmail(vm)
        vm.onIntent(AuthIntent.ResendEmail)
        advanceUntilIdle()

        coVerify(exactly = 1) { resendConfirmationEmail.invoke("user@example.com") }
        val notify: AuthEffect.Notify? = effects.filterIsInstance<AuthEffect.Notify>().firstOrNull()
        assertIs<AuthEffect.Notify>(notify)
        assertEquals(AuthMessage.ConfirmationLinkResent, notify.message)
        val checkState: AuthUiState.CheckEmail = assertIs<AuthUiState.CheckEmail>(vm.state.value)
        assertFalse(checkState.isResending)

        job.cancel()
    }

    @Test
    fun `ResendEmail error emits ShowError and resets isResending`() = runTest(testDispatcher) {
        val error = DomainException.NetworkUnavailable(RuntimeException("no net"))
        coEvery { resendConfirmationEmail.invoke(any()) } throws error

        val vm: AuthViewModel = buildViewModel()
        val effects: MutableList<AuthEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        navigateToCheckEmail(vm)
        vm.onIntent(AuthIntent.ResendEmail)
        advanceUntilIdle()

        val showError: AuthEffect.ShowError? = effects.filterIsInstance<AuthEffect.ShowError>().firstOrNull()
        assertIs<AuthEffect.ShowError>(showError)
        assertEquals(error, showError.error)
        val checkState: AuthUiState.CheckEmail = assertIs<AuthUiState.CheckEmail>(vm.state.value)
        assertFalse(checkState.isResending)

        job.cancel()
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
