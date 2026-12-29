package com.emm.justchill.shell

import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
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
class PageTappedWhileASheetOpensTest(private val gapMillis: Long, animationScale: Float) {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            factory<AuthRepository> { SignedInAuthRepository() }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<CloudSnapshots> { FakeCloudSnapshots() }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule(
        ComposeUiTestConfig(
            effectContext = object : MotionDurationScale {
                override val scaleFactor: Float = animationScale
            },
        ),
    )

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

        listOf("Límite del mes", "Categorías", "Con qué pagas", "Copia en la nube", "Privacidad")
            .forEach { page: String -> assertClosedOnTheWayBackFrom(control(page), sheet = control("Tema")) }
    }

    @Test
    fun `the files to save are closed on the way back`() {
        composeRule.openAjustes()

        assertClosedOnTheWayBackFrom(control("Copia en la nube"), sheet = control("Guardar en un archivo"))
    }

    @Test
    fun `the consent to the cloud copy is closed on the way back`() {
        composeRule.openAjustes()

        assertClosedOnTheWayBackFrom(control("Categorías"), sheet = control("Revisar"))
    }

    @Test
    fun `the months of Inicio are closed on the way back`() {
        assertClosedOnTheWayBackFrom(hasContentDescription("Ajustes"), sheet = monthTitle)
    }

    @Test
    fun `the months of Inicio are closed on the way back from another tab`() {
        composeRule.waitUntilStill(monthTitle)
        composeRule.tapThePageTwice(TwoControls(first = monthTitle, second = control("Resumen")), gapMillis)

        composeRule.tab("Inicio").performClick()

        composeRule.assertNoSheetIsOpenOver(monthTitle)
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

        assertClosedOnTheWayBackFrom(control("Me pagó"), sheet = control("Pedirle la plata"), wayBack = "Cerrar")
        assertClosedOnTheWayBackFrom(control("Pasajes"), sheet = control("Pedirle la plata"))
    }

    @Test
    fun `the days of a movement are closed on the way back from the split`() {
        composeRule.openFromInicio("Menú")

        assertClosedOnTheWayBackFrom(control("Repartir"), sheet = control("Cuándo"))
    }

    private fun assertClosedOnTheWayBackFrom(
        page: SemanticsMatcher,
        sheet: SemanticsMatcher,
        wayBack: String = "Volver",
    ) {
        composeRule.assertNoSheetIsOpenAfterBack(TwoControls(first = sheet, second = page), gapMillis, wayBack)
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms, animations at {1}")
        fun gapsAndAnimations(): List<Array<Any>> =
            listOf(0L, 10L, 16L, 32L, 65L, 100L, 150L, 300L).map { gapMillis: Long -> arrayOf<Any>(gapMillis, 1f) } +
                listOf(10L, 65L).map { gapMillis: Long -> arrayOf<Any>(gapMillis, 0f) }
    }
}
