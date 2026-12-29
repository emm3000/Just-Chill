package com.emm.justchill.shell

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupEvent
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.domain.shared.backup.cloud.CopyOwnershipStore
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

private const val COPY_IS_GONE: String = "La copia de este teléfono ya no está"
private val MORNING: LocalDateTime = LocalDateTime(2026, Month.AUGUST, 14, 9, 0)
private val NIGHT: LocalDateTime = LocalDateTime(2026, Month.AUGUST, 14, 22, 0)

@RunWith(RobolectricTestRunner::class)
class AccountSharedWithAnotherPhoneTest {

    private val snapshots = FakeCloudSnapshots(listOf(cloudSnapshotTakenAt(NIGHT)))
    private val lastUpload: Long = MORNING.toInstant(TimeZone.UTC).toEpochMilliseconds()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<AuthRepository> { SignedInAuthRepository() }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<BackupController> { PhoneWithACopy(lastUpload) }
            factory<CloudSnapshots> { snapshots }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Before
    fun rememberTheUpload() {
        host.get<CopyOwnershipStore>().settleCopiesUntil("ana", lastUpload)
    }

    @Test
    fun `Ajustes says that another phone took the place of the copy`() {
        openAjustes()

        composeRule.waitUntilDrawn(hasText(COPY_IS_GONE))
    }

    @Test
    fun `the notice offers the copies of the account to choose from`() {
        openAjustes()
        composeRule.waitUntilDrawn(hasText(COPY_IS_GONE))

        composeRule.onNode(hasText("Elegir") and hasClickAction()).performScrollTo().performClick()

        composeRule.waitUntilDrawn(hasText("Seguir con lo de este teléfono"))
    }

    @Test
    fun `opening Ajustes asks for the list once`() {
        openAjustes()
        composeRule.waitUntilDrawn(hasText(COPY_IS_GONE))
        composeRule.waitForIdle()

        assertEquals(1, snapshots.listings)
    }

    private fun openAjustes() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
    }
}

private class PhoneWithACopy(lastUpload: Long) : BackupController {

    override val isBackingUp: StateFlow<Boolean> = MutableStateFlow(false)
    override val events: Flow<BackupEvent> = emptyFlow()
    override val health: StateFlow<BackupHealth> = MutableStateFlow(
        BackupHealth.None.copy(mark = BackupMark.uploadedAt(lastUpload), canUploadToDestination = true),
    )

    override fun requestBackup(manual: Boolean): Unit = Unit

    override fun keepThisPhone(newestCopySeen: Instant): Unit = Unit

    override fun acknowledgeDestination(requestCycle: Boolean): Unit = Unit
}
