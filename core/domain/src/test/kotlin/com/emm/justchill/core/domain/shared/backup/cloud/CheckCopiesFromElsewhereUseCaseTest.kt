package com.emm.justchill.core.domain.shared.backup.cloud

import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutResult
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class CheckCopiesFromElsewhereUseCaseTest {

    private val session = SettledSession(SessionStatus.Authenticated(ANA))
    private val account = AccountWithCopies(listOf(COPY))
    private val marks: MutableMap<String, BackupMark> = mutableMapOf()
    private val decisions = DecisionsInMemory()
    private val hasCopiesFromElsewhere =
        CheckCopiesFromElsewhereUseCase(
            session,
            UndecidedCopies({ userId: String -> marks[userId] }, decisions, account),
        )

    @Test
    fun `copies that this phone never made come from elsewhere`() = runTest {
        assertTrue(hasCopiesFromElsewhere())
    }

    @Test
    fun `an account with no copies has none from elsewhere`() = runTest {
        account.copies = emptyList()

        assertFalse(hasCopiesFromElsewhere())
    }

    @Test
    fun `a phone that made a copy of the account knows them`() = runTest {
        marks[ANA.userId] = BackupMark.uploadedAt(takenAt = 1L)

        assertFalse(hasCopiesFromElsewhere())
    }

    @Test
    fun `a phone that brought a copy of the account back knows them`() = runTest {
        marks[ANA.userId] = BackupMark(snapshotTakenAt = 1L, recordedAt = 2L, holdsWholeLedger = true)

        assertFalse(hasCopiesFromElsewhere())
    }

    @Test
    fun `a copy whose name this phone wrote is its own`() = runTest {
        decisions.rememberNameWrittenHere(ANA.userId, COPY.fileName)

        assertFalse(hasCopiesFromElsewhere())
    }

    @Test
    fun `a copy of its own does not hide the one of another phone`() = runTest {
        decisions.rememberNameWrittenHere(ANA.userId, COPY.fileName)
        account.copies = listOf(COPY, COPY.copy(fileName = "backup-v6-2026-12-28T14-12-00Z.json"))

        assertTrue(hasCopiesFromElsewhere())
    }

    @Test
    fun `a phone that was kept has decided about them`() = runTest {
        decisions.keepThisPhone(ANA.userId)

        assertFalse(hasCopiesFromElsewhere())
    }

    @Test
    fun `a decision taken while the list was on its way counts`() = runTest {
        account.onListing = { decisions.keepThisPhone(ANA.userId) }

        assertFalse(hasCopiesFromElsewhere())
    }

    @Test
    fun `a copy made for another account says nothing of this one`() = runTest {
        marks["beto"] = BackupMark.uploadedAt(takenAt = 1L)

        assertTrue(hasCopiesFromElsewhere())
    }

    @Test
    fun `a phone that knows the account does not list it`() = runTest {
        marks[ANA.userId] = BackupMark.uploadedAt(takenAt = 1L)

        hasCopiesFromElsewhere()

        assertEquals(0, account.listings)
    }

    @Test
    fun `a list that could not be read is no account without copies`() = runTest {
        account.failure = DomainException.NetworkUnavailable(IllegalStateException("no signal"))

        assertFailsWith<DomainException.NetworkUnavailable> { hasCopiesFromElsewhere() }
    }

    @Test
    fun `with nobody signed in there is no account to look at`() = runTest {
        session.sessionStatus.value = SessionStatus.NotAuthenticated

        assertFailsWith<DomainException.Unauthorized> { hasCopiesFromElsewhere() }
    }
}

private class AccountWithCopies(var copies: List<CloudSnapshot>) : CloudSnapshots {

    var failure: DomainException? = null
    var onListing: () -> Unit = {}
    var listings: Int = 0
        private set

    override suspend fun newestFirst(): List<CloudSnapshot> {
        listings++
        onListing()
        failure?.let { refusal: DomainException -> throw refusal }
        return copies
    }

    override suspend fun verify(snapshot: CloudSnapshot): VerifiedCloudSnapshot = error("a check downloads nothing")
}

private class DecisionsInMemory : CopyDecisionStore {

    private val kept: MutableSet<String> = mutableSetOf()
    private val names: MutableMap<String, Set<String>> = mutableMapOf()

    override fun hasKeptThisPhone(userId: String): Boolean = userId in kept

    override fun keepThisPhone(userId: String) {
        kept += userId
    }

    override fun isAwaitingDecision(userId: String): Boolean = error("a check reads no wait")

    override fun setAwaitingDecision(userId: String, isAwaiting: Boolean): Unit = error("a check writes no wait")

    override fun namesWrittenHere(userId: String): Set<String> = names[userId].orEmpty()

    override fun rememberNameWrittenHere(userId: String, fileName: String) {
        names[userId] = namesWrittenHere(userId) + fileName
    }

    override fun copiesSettledUntil(userId: String): Long? = error("a check settles nothing")

    override fun settleCopiesUntil(userId: String, epochMillis: Long): Unit = error("a check settles nothing")

    override fun isAnotherPhoneWriting(userId: String): Boolean = error("a check asks for no other phone")

    override fun setAnotherPhoneWriting(userId: String, isWriting: Boolean): Unit =
        error("a check looks for no other phone")

    override fun clear(userId: String): Unit = error("a check forgets nothing")
}

private class SettledSession(status: SessionStatus) : AuthRepository {

    override val sessionStatus: MutableStateFlow<SessionStatus> = MutableStateFlow(status)

    override suspend fun signIn(email: String, password: String): AuthUser = ANA

    override suspend fun signUp(email: String, password: String): AuthUser = ANA

    override suspend fun signOut(): SignOutResult = SignOutResult.Revoked

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String): AuthUser = ANA

    override suspend fun deleteAccount(): Unit = Unit

    override suspend fun resendConfirmationEmail(email: String): Unit = Unit
}

private val ANA = AuthUser(userId = "ana", email = "ana@example.com")

private val COPY = CloudSnapshot(
    userId = "ana",
    fileName = "backup-v6-2026-12-27T14-12-00Z.json",
    takenAt = Instant.parse("2026-12-27T14:12:00Z"),
    takenAtLocalTime = LocalDateTime(2026, Month.DECEMBER, 27, 9, 12),
)
