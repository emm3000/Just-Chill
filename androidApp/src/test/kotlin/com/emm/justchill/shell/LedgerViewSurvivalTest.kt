package com.emm.justchill.shell

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class LedgerViewSurvivalTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val uncategorized: SemanticsMatcher = hasContentDescription("Sin categoría, Gasto −${CURRENCY_PREFIX}10.00")
    private val movement: SemanticsMatcher = hasContentDescription("Menú,", substring = true)
    private val day: SemanticsMatcher = hasContentDescription("gastaste ${CURRENCY_PREFIX}10.00", substring = true)
    private val openedDay: SemanticsMatcher = hasText("viernes 14", substring = true, ignoreCase = true) and isHeading()
    private val openedCategory: SemanticsMatcher = hasText("Sin categoría") and isHeading()

    @Before
    fun chooseTheCategories() {
        runBlocking { saveAMovement() }
        showTheApp()
        waitFor(movement)
        composeRule.onNodeWithText("Categorías").performClick()
        waitFor(uncategorized)
    }

    @Test
    fun `the chosen view survives a visit to another tab`() {
        composeRule.tab("Cuentas").performClick()
        composeRule.tab("Movimientos").performClick()

        composeRule.onNodeWithText("Categorías").assertIsSelected()
        composeRule.onNode(uncategorized).assertIsDisplayed()
    }

    @Test
    fun `the chosen view survives the recreation of the activity`() {
        recreate()

        composeRule.onNodeWithText("Categorías").assertIsSelected()
        composeRule.onNode(uncategorized).assertIsDisplayed()
    }

    @Test
    fun `an opened category survives the recreation of the activity`() {
        composeRule.onNode(uncategorized).performClick()

        recreate()

        composeRule.onNode(openedCategory).assertIsDisplayed()
        composeRule.onNode(movement).assertIsDisplayed()
    }

    @Test
    fun `back from a movement returns to the category it was opened from`() {
        composeRule.onNode(uncategorized).performClick()
        composeRule.onNode(movement).performClick()

        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.onNode(openedCategory).assertIsDisplayed()
        composeRule.onNode(movement).assertIsDisplayed()
    }

    @Test
    fun `the days survive a visit to another tab`() {
        chooseTheDays()

        composeRule.tab("Cuentas").performClick()
        composeRule.tab("Movimientos").performClick()

        composeRule.onNodeWithText("Días").assertIsSelected()
        composeRule.onNode(day).assertExists()
    }

    @Test
    fun `the days survive the recreation of the activity`() {
        chooseTheDays()

        recreate()

        composeRule.onNodeWithText("Días").assertIsSelected()
        composeRule.onNode(day).assertExists()
    }

    @Test
    fun `an opened day survives the recreation of the activity`() {
        chooseTheDays()
        composeRule.onNode(day).performScrollTo().performClick()

        recreate()

        composeRule.onNode(
            hasText("viernes 14", substring = true, ignoreCase = true) and isHeading(),
        ).assertIsDisplayed()
        composeRule.onNode(movement).assertIsDisplayed()
    }

    private fun chooseTheDays() {
        composeRule.onNodeWithText("Días").performClick()
        waitFor(day)
    }

    private fun waitFor(node: SemanticsMatcher) {
        composeRule.waitUntil { composeRule.onAllNodes(node).fetchSemanticsNodes().isNotEmpty() }
    }

    private suspend fun saveAMovement() {
        val account = AccountUpsert(AccountId("yape"), "Yape")
        host.get<AccountRepository>().create(account)
        host.get<TransactionRepository>().create(
            TransactionInsert(
                type = TransactionType.Spend,
                amount = Money(1_000L),
                description = "Menú",
                categoryId = null,
                occurredAt = LocalDateTime(2026, Month.AUGUST, 14, 13, 0),
                accountId = account.accountId,
            ),
        )
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        showTheApp()
        composeRule.waitForIdle()
    }

    private fun showTheApp() {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        }
    }
}
