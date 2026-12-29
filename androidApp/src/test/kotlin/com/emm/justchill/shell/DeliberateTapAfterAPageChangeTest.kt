package com.emm.justchill.shell

import android.view.ViewConfiguration
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class DeliberateTapAfterAPageChangeTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module { single { LedgerDatabase(database = get(), io = Dispatchers.Unconfined) } },
    )

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val anotar: SemanticsMatcher = hasContentDescription("Anotar movimiento")
    private val emptyAmount: SemanticsMatcher = hasContentDescription("Sin monto")
    private val limitOffer: SemanticsMatcher = hasText("Poner un límite") and hasClickAction()

    @Before
    fun openTheApp() {
        host.saveASpend()
        runBlocking {
            host.get<CategoryRepository>().create(
                CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend),
            )
        }
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntilOnInicio(limitOffer)
    }

    @Test
    fun `any digit pressed as the pad opens is typed`() {
        (0..9).forEach { digit: Int ->
            tapThen(anotar) { composeRule.onNode(hasContentDescription("$digit")).performClick() }

            composeRule.onNode(emptyAmount).assertDoesNotExist()
            composeRule.onNode(hasContentDescription("Cerrar")).performClick()
            composeRule.waitUntilOnInicio(limitOffer)
        }
    }

    @Test
    fun `the same digit pressed twice in a row is two digits`() {
        composeRule.onNode(anotar).performClick()
        composeRule.waitUntilDrawn(emptyAmount)

        composeRule.doubleTapInPlace(hasContentDescription("5"), gapMillis = 50L)

        composeRule.onNode(hasContentDescription("Guardar S/\u00A055.00 en Comida")).assertIsDisplayed()
    }

    @Test
    fun `a second tab tapped right after the first one opens`() {
        tapThen(isTab("Resumen")) { composeRule.tab("Deudas").performClick() }

        composeRule.tab("Deudas").assertIsSelected()
    }

    @Test
    fun `a tab tapped where the last page was left opens once a double tap has passed`() {
        openTheLimitPad()

        composeRule.doubleTapInPlace(
            hasText("Seguir sin límite") and hasClickAction(),
            gapMillis = ViewConfiguration.getDoubleTapTimeout() + 16L,
        )

        composeRule.tab("Resumen").assertIsSelected()
    }

    @Test
    fun `a tab that TalkBack activates as the bar appears opens`() {
        openTheLimitPad()

        tapThen(hasText("Seguir sin límite") and hasClickAction()) {
            composeRule.tab("Resumen").performSemanticsAction(SemanticsActions.OnClick)
        }

        composeRule.tab("Resumen").assertIsSelected()
    }

    @Test
    fun `Back pressed as a page opens leaves it`() {
        tapThen(anotar) {
            composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        }

        composeRule.waitUntilGone(emptyAmount, from = anotar)
    }

    private fun openTheLimitPad() {
        composeRule.onNode(limitOffer).performClick()
        composeRule.waitUntilDrawn(hasText("Seguir sin límite"))
    }

    private fun tapThen(first: SemanticsMatcher, act: () -> Unit) {
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(first).performClick()
        composeRule.letTheHostWorkFor(50L)
        act()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }
}
