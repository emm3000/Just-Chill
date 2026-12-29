package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.database.category.DefaultCategoryRepository
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.testing.RecoveringRead
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val UNREADABLE: String = "No pudimos leer tu data"
private const val UNREAD_CATEGORIES: String = "No pudimos leer tus categorías"
private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L

@RunWith(RobolectricTestRunner::class)
class UnreadableCategoryCountTest {

    private val salary = Category(
        categoryId = CategoryId("salary"),
        name = "Sueldo",
        icon = "star",
        color = "green",
        categoryType = CategoryType.Income,
    )
    private val categories: RecoveringRead<List<Category>> = RecoveringRead(listOf(salary))

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<CategoryRepository> { RecoveringCategoryRepository(DefaultCategoryRepository(get()), categories) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `coming back to Ajustes counts the categories that could not be read`() {
        failToReadAjustes()
        composeRule.onNodeWithContentDescription("Volver").performClick()

        categories.isReadable = true
        composeRule.openAjustes()

        composeRule.onNodeWithText("1 categoría").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(UNREAD_CATEGORIES, substring = true).assertDoesNotExist()
    }

    @Test
    fun `a read error held under another screen is not repeated once Ajustes is read`() {
        failToReadAjustes()
        composeRule.onNodeWithText("Privacidad").performScrollTo().performClick()
        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()

        categories.isReadable = true
        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.onNodeWithText("1 categoría").assertExists()
        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
    }

    private fun failToReadAjustes() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText(UNREADABLE).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(UNREAD_CATEGORIES, substring = true).assertExists()
    }
}
