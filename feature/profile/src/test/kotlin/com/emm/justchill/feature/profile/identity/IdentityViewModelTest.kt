package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.domain.auth.DeleteUserAccountUseCase
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutResult
import com.emm.justchill.core.domain.auth.SignOutUseCase
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.BackupEraser
import com.emm.justchill.core.domain.shared.backup.BackupRecordEraser
import com.emm.justchill.core.domain.shared.backup.DeleteAnswer
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.NoOpDiagnosticsLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals

class IdentityViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val auth = FakeAuthRepository()
    private val offline: DomainException = DomainException.NetworkUnavailable(IOException("offline"))
    private var erasedFor: List<String> = emptyList()
    private var forgotten: List<String> = emptyList()
    private var eraseFailure: DomainException? = null

    @Test
    fun `signing out leaves the page once, with its notice`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        val effects: List<IdentityEffect> = effectsOf(vm)

        vm.onIntent(IdentityIntent.SignOutClicked)
        auth.signOutAnswer.complete(SignOutResult.Revoked)
        advanceUntilIdle()

        assertEquals(listOf<IdentityEffect>(IdentityEffect.Leave(IdentityNotice.SessionClosed)), effects)
    }

    @Test
    fun `a sign-out that did not reach the server says so`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        val effects: List<IdentityEffect> = effectsOf(vm)

        vm.onIntent(IdentityIntent.SignOutClicked)
        auth.signOutAnswer.complete(SignOutResult.LocalOnly)
        advanceUntilIdle()

        assertEquals(listOf<IdentityEffect>(IdentityEffect.Leave(IdentityNotice.SessionClosedLocallyOnly)), effects)
    }

    @Test
    fun `a sign-out that failed stays on the page`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        val effects: List<IdentityEffect> = effectsOf(vm)

        vm.onIntent(IdentityIntent.SignOutClicked)
        auth.signOutAnswer.completeExceptionally(offline)
        advanceUntilIdle()

        assertEquals(listOf<IdentityEffect>(IdentityEffect.Tell(IdentityNotice.NotDone(offline))), effects)
        assertEquals(IdentityOperation.None, vm.state.value.operation)
    }

    @Test
    fun `while it signs out nothing else starts`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(IdentityIntent.SignOutClicked)
        vm.onIntent(IdentityIntent.SignOutClicked)
        vm.onIntent(IdentityIntent.DeleteClicked)
        advanceUntilIdle()

        assertEquals(IdentityOperation.SigningOut, vm.state.value.operation)
        assertEquals(1, auth.signOutsAsked)
    }

    @Test
    fun `deleting asks first`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(IdentityIntent.DeleteClicked)
        advanceUntilIdle()

        assertEquals(IdentityOperation.Deletion(), vm.state.value.operation)
        assertEquals(0, auth.deletionsAsked)
    }

    @Test
    fun `changing one's mind deletes nothing`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(IdentityIntent.DeleteClicked)

        vm.onIntent(IdentityIntent.DeleteDismissed)
        advanceUntilIdle()

        assertEquals(IdentityOperation.None, vm.state.value.operation)
        assertEquals(0, auth.deletionsAsked)
    }

    @Test
    fun `a confirmation with no question open deletes nothing`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(IdentityIntent.DeleteConfirmed)
        advanceUntilIdle()

        assertEquals(0, auth.deletionsAsked)
    }

    @Test
    fun `a deletion under way is neither repeated nor closed`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(IdentityIntent.DeleteClicked)

        vm.onIntent(IdentityIntent.DeleteConfirmed)
        advanceUntilIdle()
        vm.onIntent(IdentityIntent.DeleteConfirmed)
        vm.onIntent(IdentityIntent.DeleteDismissed)
        advanceUntilIdle()

        assertEquals(IdentityOperation.Deletion(isRunning = true), vm.state.value.operation)
        assertEquals(1, auth.deletionsAsked)
    }

    @Test
    fun `a deleted account leaves the page once, with its notice`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        val effects: List<IdentityEffect> = effectsOf(vm)
        vm.onIntent(IdentityIntent.DeleteClicked)

        vm.onIntent(IdentityIntent.DeleteConfirmed)
        auth.deletionAnswer.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf<IdentityEffect>(IdentityEffect.Leave(IdentityNotice.IdentityDeleted)), effects)
        assertEquals(listOf("ana"), erasedFor)
    }

    @Test
    fun `a deletion that only erased the copies says so with its reason`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        val effects: List<IdentityEffect> = effectsOf(vm)
        vm.onIntent(IdentityIntent.DeleteClicked)

        vm.onIntent(IdentityIntent.DeleteConfirmed)
        auth.deletionAnswer.completeExceptionally(offline)
        advanceUntilIdle()

        assertEquals(
            IdentityOperation.Deletion(
                failure = "Tus copias ya no están en la nube, pero no pudimos eliminar tu cuenta. " +
                    "Sin conexión — revisa tu internet",
                failureCount = 1,
            ),
            vm.state.value.operation,
        )
        assertEquals(listOf("ana"), forgotten)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a deletion that stopped at the copies says that the account is still there`() = runTest(testDispatcher) {
        eraseFailure = DomainException.BackupsNotErased(failedCount = 1, hasErasedSome = false)
        val vm: IdentityViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(IdentityIntent.DeleteClicked)

        vm.onIntent(IdentityIntent.DeleteConfirmed)
        advanceUntilIdle()

        assertEquals(
            IdentityOperation.Deletion(
                failure = "No pudimos borrar tus copias de la nube. Tu cuenta no fue eliminada",
                failureCount = 1,
            ),
            vm.state.value.operation,
        )
        assertEquals(emptyList(), forgotten)
        assertEquals(0, auth.deletionsAsked)
    }

    @Test
    fun `a deletion that stopped among the copies says that it had begun`() = runTest(testDispatcher) {
        eraseFailure = DomainException.BackupsNotErased(failedCount = 1, hasErasedSome = true)
        val vm: IdentityViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(IdentityIntent.DeleteClicked)

        vm.onIntent(IdentityIntent.DeleteConfirmed)
        advanceUntilIdle()

        assertEquals(
            IdentityOperation.Deletion(
                failure = "Empezamos a borrar tus copias de la nube y no terminamos. Tu cuenta no fue eliminada",
                failureCount = 1,
            ),
            vm.state.value.operation,
        )
        assertEquals(0, auth.deletionsAsked)
    }

    @Test
    fun `where the cloud copy is off a deletion that lost the connection speaks of no copy`() =
        runTest(testDispatcher) {
            assertEquals(
                "No terminamos de eliminar tu cuenta. Sin conexión — revisa tu internet",
                failureWithoutTheCloud { auth.deletionAnswer.completeExceptionally(offline) },
            )
            assertEquals(1, auth.deletionsAsked)
        }

    @Test
    fun `where the cloud copy is off a deletion that erased nothing says that the account is still there`() =
        runTest(testDispatcher) {
            eraseFailure = DomainException.BackupsNotErased(failedCount = 0, hasErasedSome = false)

            assertEquals("No pudimos eliminar tu cuenta. Inténtalo de nuevo más tarde", failureWithoutTheCloud())
            assertEquals(0, auth.deletionsAsked)
        }

    @Test
    fun `where the cloud copy is off a deletion that stopped half way says that it had begun`() =
        runTest(testDispatcher) {
            eraseFailure = DomainException.BackupsNotErased(failedCount = 1, hasErasedSome = true)

            assertEquals(
                "Empezamos a borrar lo que guarda tu cuenta y no terminamos. Tu cuenta no fue eliminada",
                failureWithoutTheCloud(),
            )
            assertEquals(0, auth.deletionsAsked)
        }

    @Test
    fun `where the cloud copy is off deleting still erases what an older build left in the storage`() =
        runTest(testDispatcher) {
            val vm: IdentityViewModel = buildViewModel(isCloudBackupAvailable = false)
            val effects: List<IdentityEffect> = effectsOf(vm)
            vm.onIntent(IdentityIntent.DeleteClicked)

            vm.onIntent(IdentityIntent.DeleteConfirmed)
            auth.deletionAnswer.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf("ana"), erasedFor)
            assertEquals(1, auth.deletionsAsked)
            assertEquals(listOf<IdentityEffect>(IdentityEffect.Leave(IdentityNotice.IdentityDeleted)), effects)
        }

    @Test
    fun `a session that ended during a failed deletion is told in the same words`() {
        val notice = IdentityNotice.NotDone(DomainException.IdentityNotDeleted(offline))

        assertEquals(
            "No terminamos de eliminar tu cuenta. Sin conexión — revisa tu internet",
            notice.toText(isCloudBackupAvailable = false),
        )
        assertEquals(
            "Tus copias ya no están en la nube, pero no pudimos eliminar tu cuenta. Sin conexión — revisa tu internet",
            notice.toText(isCloudBackupAvailable = true),
        )
    }

    @Test
    fun `a deletion that failed can be tried again`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        val effects: List<IdentityEffect> = effectsOf(vm)
        vm.onIntent(IdentityIntent.DeleteClicked)
        vm.onIntent(IdentityIntent.DeleteConfirmed)
        auth.deletionAnswer.completeExceptionally(offline)
        advanceUntilIdle()

        auth.deletionAnswer = CompletableDeferred(Unit)
        vm.onIntent(IdentityIntent.DeleteConfirmed)
        advanceUntilIdle()

        assertEquals(2, auth.deletionsAsked)
        assertEquals(listOf<IdentityEffect>(IdentityEffect.Leave(IdentityNotice.IdentityDeleted)), effects)
    }

    @Test
    fun `a session that ends by itself leaves without a word`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        val effects: List<IdentityEffect> = effectsOf(vm)

        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        advanceUntilIdle()

        assertEquals(listOf<IdentityEffect>(IdentityEffect.Leave(notice = null)), effects)
    }

    @Test
    fun `a page already left does not leave again`() = runTest(testDispatcher) {
        val vm: IdentityViewModel = buildViewModel()
        val effects: List<IdentityEffect> = effectsOf(vm)
        auth.sessionStatus.value = SessionStatus.NotAuthenticated
        advanceUntilIdle()

        vm.onIntent(IdentityIntent.SignOutClicked)
        auth.signOutAnswer.complete(SignOutResult.Revoked)
        advanceUntilIdle()

        assertEquals(1, auth.signOutsAsked)
        assertEquals(listOf<IdentityEffect>(IdentityEffect.Leave(notice = null)), effects)
    }

    @Test
    fun `each notice says that the data stays on the phone`() {
        for (isCloud: Boolean in listOf(true, false)) {
            assertEquals(
                "Sesión cerrada. Tus datos siguen en este teléfono.",
                IdentityNotice.SessionClosed.toText(isCloud),
            )
            assertEquals(
                "Sesión cerrada en este teléfono. No llegamos al servidor, así que tu acceso sigue activo hasta que " +
                    "venza. Tus datos siguen aquí.",
                IdentityNotice.SessionClosedLocallyOnly.toText(isCloud),
            )
            assertEquals(
                "Cuenta eliminada. Tus datos siguen en este teléfono.",
                IdentityNotice.IdentityDeleted.toText(isCloud),
            )
        }
    }

    private fun TestScope.effectsOf(vm: IdentityViewModel): List<IdentityEffect> {
        val effects: MutableList<IdentityEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        advanceUntilIdle()
        return effects
    }

    private fun TestScope.failureWithoutTheCloud(whileDeleting: () -> Unit = {}): String? {
        val vm: IdentityViewModel = buildViewModel(isCloudBackupAvailable = false)
        advanceUntilIdle()
        vm.onIntent(IdentityIntent.DeleteClicked)
        vm.onIntent(IdentityIntent.DeleteConfirmed)
        whileDeleting()
        advanceUntilIdle()
        return (vm.state.value.operation as? IdentityOperation.Deletion)?.failure
    }

    private fun buildViewModel(isCloudBackupAvailable: Boolean = true): IdentityViewModel = IdentityViewModel(
        getSessionStatus = GetSessionStatusUseCase(auth),
        signOut = SignOutUseCase(auth),
        deleteUserAccount = DeleteUserAccountUseCase(
            authRepository = auth,
            backupEraser = object : BackupEraser {
                override suspend fun eraseOwnedBackups(userId: String) {
                    eraseFailure?.let { failure: DomainException -> throw failure }
                    erasedFor += userId
                }
            },
            backupRecordEraser = object : BackupRecordEraser {
                override fun forget(userId: String) {
                    forgotten += userId
                }

                override suspend fun forgetMarkUnlessRefused(
                    userId: String,
                    deleteCopy: suspend () -> DeleteAnswer,
                ): DeleteAnswer = deleteCopy()
            },
            remoteWriteMutex = RemoteWriteMutex(),
            logger = NoOpDiagnosticsLogger(),
        ),
        backupAvailability = FakeBackupAvailability(isCloudBackupAvailable),
    )
}
