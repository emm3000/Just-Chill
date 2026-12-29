package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeCloudSnapshots
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config

@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1600dp")
class SheetTappedAsAPageOpensTest(private val gapMillis: Long) {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            factory<AuthRepository> { SignedInAuthRepository() }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<CloudSnapshots> { FakeCloudSnapshots() }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val monthTitle: SemanticsMatcher = control("Agosto")

    @Before
    fun openTheApp() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntilOnInicio(movementRow("Menú"))
    }

    @Test
    fun `the themes of Ajustes are closed on the way back`() {
        composeRule.openAjustes()

        assertClosedOnTheWayBackFrom(control("Categorías"), sheet = control("Tema"))
    }

    @Test
    fun `the consent to the cloud copy is closed on the way back`() {
        composeRule.openAjustes()

        assertClosedOnTheWayBackFrom(control("Copia en la nube"), sheet = control("Revisar"))
    }

    @Test
    fun `the months of Inicio are closed on the way back`() {
        assertClosedOnTheWayBackFrom(hasContentDescription("Ajustes"), sheet = monthTitle)
    }

    @Test
    fun `the months of Resumen are closed on the way back`() {
        composeRule.tab("Resumen").performClick()

        assertClosedOnTheWayBackFrom(control("Sin categoría"), sheet = monthTitle)
    }

    @Test
    fun `the request for money is closed on the way back`() {
        composeRule.openDeudas()
        composeRule.tapOnceDrawn(control("Ana"))

        assertClosedOnTheWayBackFrom(control("Pasajes") and !hasText("Nota"), sheet = control("Pedirle la plata"))
    }

    private fun assertClosedOnTheWayBackFrom(page: SemanticsMatcher, sheet: SemanticsMatcher) {
        composeRule.assertNoSheetIsOpenAfterBack(TwoControls(first = page, second = sheet), gapMillis)
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms")
        fun gapsBeforeTheNewPageCoversTheRow(): List<Long> = listOf(0L, 5L, 10L, 16L)
    }
}
