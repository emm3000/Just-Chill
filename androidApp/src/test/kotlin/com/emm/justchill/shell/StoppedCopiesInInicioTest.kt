package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeDriveCopies
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class StoppedCopiesInInicioTest {

    private val drive = FakeDriveCopies()
    private var isAvailable: Boolean = true
    private val line: SemanticsMatcher = hasText("Tu cuenta de Google está llena. Libera espacio para tus copias")

    @get:Rule(order = 0)
    val host = AppHostRule(
        module {
            single<DriveCopies> { drive }
            single<BackupAvailability> { FakeBackupAvailability(isAvailable) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the line leads to the page of the copies and goes away once one goes up`() {
        openInicioWithAFullAccount()
        composeRule.tapOnceDrawn(line)

        composeRule.tapOnceDrawn(hasText("Guardar ahora"))
        composeRule.waitUntilDrawn(hasText("Última copia", substring = true))
        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.waitUntilGone(line, from = hasText("Gastaste", substring = true))
        assertEquals(1, drive.names.size)
    }

    @Test
    fun `where copies are not available Inicio has no line and Google is asked nothing`() {
        isAvailable = false
        openInicioWithAFullAccount()
        composeRule.waitUntilStill(hasText("Gastaste", substring = true))

        composeRule.onNode(line).assertDoesNotExist()
        assertEquals(0, drive.requestCount)
    }

    private fun openInicioWithAFullAccount() {
        host.saveASpend()
        val memory: DriveCopyMemory = host.get()
        memory.turnOn()
        memory.recordFailure(DriveCopyFailure.DriveFull)
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }
}
