package com.emm.justchill.feature.category.addcategory

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CreateCategoryUseCase
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.category.FakeCategoryRepository
import com.emm.justchill.feature.category.PageRule
import com.emm.justchill.feature.category.cursor
import com.emm.justchill.feature.category.food
import com.emm.justchill.feature.category.inOneFrame
import com.emm.justchill.feature.category.nameField
import com.emm.justchill.feature.category.pressingDone
import com.emm.justchill.feature.category.shownText
import com.emm.justchill.feature.category.tapping
import com.emm.justchill.feature.category.typing
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class NewNameTypingTest {

    @get:Rule
    val composeRule: PageRule = createAndroidComposeRule<ComponentActivity>()

    private val repository: FakeCategoryRepository = FakeCategoryRepository(food)
    private var viewModel: AddCategoryViewModel = newViewModel(initialName = "")

    @Test
    fun `the name brought from the pad is there with the cursor at its end`() {
        open(initialName = "Mascotas")

        assertEquals("Mascotas", composeRule.nameField().shownText())
        assertEquals(TextRange("Mascotas".length), composeRule.nameField().cursor())
    }

    @Test
    fun `the name brought from the pad leaves without a question`() {
        open(initialName = "Mascotas")

        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitForIdle()

        assertFalse(viewModel.state.value.isLeaveAsked)
    }

    @Test
    fun `the last letter is created with the button`() {
        open(initialName = "Mascota")

        composeRule.inOneFrame(
            composeRule.nameField().typing("s"),
            composeRule.onNodeWithText("Crear «Mascota»").tapping(),
        )

        assertEquals("Mascotas", repository.created.single().name)
    }

    @Test
    fun `the last letter is created with the done key`() {
        open(initialName = "Mascota")

        composeRule.inOneFrame(composeRule.nameField().typing("s"), composeRule.nameField().pressingDone())

        assertEquals("Mascotas", repository.created.single().name)
    }

    @Test
    fun `the first letter typed in the frame of Back is asked about`() {
        open(initialName = "")

        composeRule.inOneFrame(
            composeRule.nameField().typing("M"),
            composeRule.onNodeWithContentDescription("Volver").tapping(),
        )

        assertTrue(viewModel.state.value.isLeaveAsked)
    }

    @Test
    fun `staying on the page leaves the name without the focus`() {
        open(initialName = "")
        composeRule.nameField().performTextInput("M")
        composeRule.waitForIdle()
        composeRule.nameField().assertIsFocused()
        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.onNodeWithText("Seguir editando").performClick()
        composeRule.waitForIdle()

        assertFalse(viewModel.state.value.isLeaveAsked)
        composeRule.nameField().assertIsNotFocused()
    }

    @Test
    fun `a name that came back after a recreation is created as it is shown`() {
        open(initialName = "Mascotas")
        composeRule.nameField().performTextInput(" y plantas")
        composeRule.nameField().performTextInputSelection(TextRange(1, 3))
        recreate()
        val shown: String = composeRule.nameField().shownText()
        assertEquals(TextRange(1, 3), composeRule.nameField().cursor())

        composeRule.onNodeWithText("Crear «Mascotas y plantas»").performClick()
        composeRule.waitForIdle()

        assertEquals("Mascotas y plantas", shown)
        assertEquals(shown, repository.created.single().name)
    }

    @Test
    fun `after the process ends the name brought from the pad is created as it is shown`() {
        open(initialName = "Mascotas")
        composeRule.nameField().performTextInput(" y plantas")
        composeRule.waitForIdle()
        viewModel = newViewModel(initialName = "Mascotas")
        recreate()
        val shown: String = composeRule.nameField().shownText()

        composeRule.onNodeWithText("Crear «Mascotas»").performClick()
        composeRule.waitForIdle()

        assertEquals("Mascotas", shown)
        assertEquals(shown, repository.created.single().name)
    }

    private fun newViewModel(initialName: String): AddCategoryViewModel = AddCategoryViewModel(
        createCategory = CreateCategoryUseCase(
            repository,
            object : UniqueIdProvider {
                override val id: String = "new"
            },
        ),
        initialType = CategoryType.Spend,
        initialName = initialName,
    )

    private fun open(initialName: String) {
        viewModel = newViewModel(initialName)
        show()
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        show()
    }

    private fun show() {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.setContent {
                val state: AddCategoryUiState by viewModel.state.collectAsStateWithLifecycle()
                EmmTheme { AddCategoryScreen(state = state, onIntent = viewModel::onIntent) }
            }
        }
        composeRule.waitForIdle()
    }
}
