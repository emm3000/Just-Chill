package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.SelectableCategory
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private data class MovementFormRoute(val id: String) : FormAwaitingResultRoute

@RunWith(RobolectricTestRunner::class)
class ScreenResultsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var results: ScreenResults

    private val shoes = SelectableCategory(
        categoryId = CategoryId("shoes"),
        name = "Zapatos",
        iconId = "checkroom",
        categoryType = CategoryType.Spend,
        colorId = "catGraphite",
    )

    @Test
    fun `a created category comes back whole from a restore, for the form that asked for it`() {
        val restoration: StateRestorationTester = renderResults()
        composeRule.runOnIdle { results.createdCategory.post(CreatedCategory(shoes, MovementFormRoute("pad"))) }

        restoration.emulateSavedInstanceStateRestore()

        val restored: CreatedCategory = checkNotNull(results.createdCategory.pending)
        assertEquals(shoes, restored.category)
        assertTrue(restored.isFor(MovementFormRoute("pad")))
    }

    @Test
    fun `a created account comes back from a restore, for the form that asked for it`() {
        val restoration: StateRestorationTester = renderResults()
        composeRule.runOnIdle {
            results.createdAccount.post(CreatedAccount(AccountId("plin"), MovementFormRoute("pad")))
        }

        restoration.emulateSavedInstanceStateRestore()

        val restored: CreatedAccount = checkNotNull(results.createdAccount.pending)
        assertEquals(AccountId("plin"), restored.accountId)
        assertTrue(restored.isFor(MovementFormRoute("pad")))
    }

    @Test
    fun `a saved month comes back from a restore`() {
        val restoration: StateRestorationTester = renderResults()
        composeRule.runOnIdle { results.savedMonth.post(YearMonth(2026, Month.JULY)) }

        restoration.emulateSavedInstanceStateRestore()

        assertEquals(YearMonth(2026, Month.JULY), results.savedMonth.pending)
    }

    @Test
    fun `the type asked of an open pad comes back from a restore`() {
        val restoration: StateRestorationTester = renderResults()
        composeRule.runOnIdle { results.padType.post(TransactionType.Income) }

        restoration.emulateSavedInstanceStateRestore()

        assertEquals(TransactionType.Income, results.padType.pending)
    }

    @Test
    fun `the file picked to import never enters saved state`() {
        val restoration: StateRestorationTester = renderResults()
        composeRule.runOnIdle { results.pickedFile.post(PickedFile.Text("{}")) }

        restoration.emulateSavedInstanceStateRestore()

        assertNull(results.pickedFile.pending)
    }

    @Test
    fun `a result for a hidden form waits for it and is applied once`() {
        val applied: MutableList<String> = mutableListOf()
        var shown: MovementFormRoute by mutableStateOf(MovementFormRoute("pad"))
        composeRule.setContent {
            results = rememberScreenResults()
            val form: MovementFormRoute = shown
            ResultEffect(results.createdCategory, isMine = { it.isFor(form) }) { created ->
                applied += "${created.category.name} on ${form.id}"
            }
        }

        composeRule.runOnIdle { results.createdCategory.post(CreatedCategory(shoes, MovementFormRoute("edit"))) }
        composeRule.waitForIdle()
        val whileHidden: List<String> = applied.toList()
        listOf("edit", "pad", "edit").forEach { form ->
            composeRule.runOnIdle { shown = MovementFormRoute(form) }
            composeRule.waitForIdle()
        }

        assertEquals(emptyList(), whileHidden, "The visible form took a result meant for the hidden one")
        assertEquals(listOf("Zapatos on edit"), applied)
    }

    private fun renderResults(): StateRestorationTester {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { results = rememberScreenResults() }
        return restoration
    }
}
