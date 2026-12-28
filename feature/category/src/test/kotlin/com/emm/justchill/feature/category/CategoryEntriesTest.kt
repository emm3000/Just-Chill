package com.emm.justchill.feature.category

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CreateCategoryUseCase
import com.emm.justchill.core.domain.category.DeleteCategoryUseCase
import com.emm.justchill.core.domain.category.MovementCountsRepository
import com.emm.justchill.core.domain.category.UpdateCategoryUseCase
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.CaptureRoute
import com.emm.justchill.core.ui.navigation.CreatedCategory
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.ScreenResults
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.serialization.Serializable
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@Serializable
private data object TabRoute : BottomBarRoute

@Serializable
private data object PadRoute : CaptureRoute

private object FixedId : UniqueIdProvider {
    override val id: String = "new"
}

private object SilentPlatformHostActions : PlatformHostActions {
    override val showGoogleSignIn: Boolean = false
    override val supportsPrivacyPolicy: Boolean = false
    override val supportsBackup: Boolean = false
    override val onShareText: (String, String) -> Unit = { _, _ -> }
    override val onOpenEmailApp: () -> Unit = {}
    override val requestExport: (String, String, (FileSaveResult) -> Unit) -> Unit = { _, _, _ -> }
    override val requestImport: (() -> Unit) -> Unit = {}
    override val shareCsv: (String, String, () -> Unit) -> Unit = { _, _, _ -> }
}

@RunWith(RobolectricTestRunner::class)
class CategoryEntriesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val repository = FakeCategoryRepository(food, transport)
    private val backStack: NavBackStack<NavKey> = NavBackStack(TabRoute)
    private val messages: MutableList<String> = mutableListOf()
    private val createdForPad: MutableState<CreatedCategory?> = mutableStateOf(null)
    private val graph: KoinApplication = koinApplication {
        modules(
            categoryModule,
            module {
                single<CategoryRepository> { repository }
                single<MovementCountsRepository> { FakeMovementCountsRepository() }
                single { CreateCategoryUseCase(get(), FixedId) }
                single { UpdateCategoryUseCase(get()) }
                single { DeleteCategoryUseCase(get()) }
            },
        )
    }

    @Test
    fun `a double tap on a row opens its editor once`() {
        open(CategoriesListRoute)

        composeRule.onNodeWithText("Comida").performTouchInput { doubleClick() }
        composeRule.waitForIdle()

        assertEquals(listOf(TabRoute, CategoriesListRoute, EditCategoryRoute("food")), backStack.toList())
    }

    @Test
    fun `a new category keeps the type of its list`() {
        open(CategoriesListRoute)
        composeRule.onNodeWithText("Ingresos").performClick()
        composeRule.onNodeWithText("Ingresos").assertIsSelected()

        composeRule.onNodeWithContentDescription("Nueva categoría").performClick()
        composeRule.waitForIdle()

        assertEquals(CategoryRoute(initialType = CategoryType.Income), backStack.last())
    }

    @Test
    fun `a created category is told on the way back to its list`() {
        open(CategoryRoute())
        composeRule.onNodeWithText("ej. Comida").performTextInput("Zapatos")

        composeRule.onNodeWithText("Crear «Zapatos»").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Categoría «Zapatos» creada"), messages)
        assertEquals(listOf<NavKey>(TabRoute), backStack.toList())
    }

    @Test
    fun `an income created for the pad is written and returned as an income`() {
        backStack.add(PadRoute)
        open(CategoryRoute(initialType = CategoryType.Income, forMovement = CategoryForMovement(centsToSave = null)))
        composeRule.onNodeWithText("ej. Sueldo").performTextInput("Alquiler")

        composeRule.onNodeWithText("Crear «Alquiler»").performClick()
        composeRule.waitForIdle()

        assertEquals(CategoryType.Income, repository.created.single().categoryType)
        assertEquals(CategoryType.Income, createdForPad.value?.category?.categoryType)
    }

    @Test
    fun `a category created for the pad goes back to it in silence`() {
        backStack.add(PadRoute)
        open(CategoryRoute(forMovement = CategoryForMovement(centsToSave = null)))
        composeRule.onNodeWithText("ej. Comida").performTextInput("Zapatos")

        composeRule.onNodeWithText("Crear «Zapatos»").performClick()
        composeRule.waitForIdle()

        assertEquals(emptyList(), messages)
        assertEquals(listOf(TabRoute, PadRoute), backStack.toList())
        assertEquals("Zapatos", createdForPad.value?.category?.name)
    }

    @Test
    fun `a double tap on the button that also saves creates one category`() {
        backStack.add(PadRoute)
        open(CategoryRoute(initialName = "Mascotas", forMovement = CategoryForMovement(centsToSave = 1_800L)))

        composeRule.onNodeWithText("Crear y guardar S/\u00A018.00").performTouchInput { doubleClick() }
        composeRule.waitForIdle()

        assertEquals("Mascotas", repository.created.single().name)
        assertEquals("Mascotas", createdForPad.value?.category?.name)
        assertEquals(listOf(TabRoute, PadRoute), backStack.toList())
    }

    @Test
    fun `the name of what has no category is refused with its reason`() {
        open(CategoryRoute(initialName = "Sin categoría"))

        composeRule.onNodeWithText("Crear «Sin categoría»").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("es para lo que no tiene una", substring = true, useUnmergedTree = true)
            .assertIsDisplayed()
        assertEquals(emptyList(), repository.created)
    }

    @Test
    fun `saved changes are told on the way back`() {
        open(EditCategoryRoute("food"))
        composeRule.onNode(hasSetTextAction()).performTextReplacement("Almuerzos")

        composeRule.onNodeWithText("Guardar cambios").performClick()
        composeRule.waitForIdle()

        assertEquals("Almuerzos", repository.updates.single().name)
        assertEquals(listOf("Cambios guardados"), messages)
        assertEquals(listOf<NavKey>(TabRoute), backStack.toList())
    }

    @Test
    fun `a deleted category is told on the way back`() {
        open(EditCategoryRoute("food"))
        composeRule.onNodeWithText("Borrar categoría").performClick()
        composeRule.onNode(hasText("Borrar categoría") and hasAnyAncestor(isDialog())).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(food.categoryId), repository.deleted)
        assertEquals(listOf("Categoría «Comida» borrada"), messages)
        assertEquals(listOf<NavKey>(TabRoute), backStack.toList())
    }

    private fun open(route: NavKey) {
        backStack.add(route)
        val bindings = NavHostBindings(
            tabStacks = TabBackStacks(
                home = TabRoute,
                stacks = mapOf(TabRoute to backStack),
                selectedTab = mutableStateOf(TabRoute),
            ),
            snackbarHostState = SnackbarHostState(),
            platform = SilentPlatformHostActions,
            results = ScreenResults(
                createdCategory = ResultSlot(createdForPad),
                savedMonth = ResultSlot(mutableStateOf(null)),
                pickedFile = ResultSlot(mutableStateOf(null)),
                padType = ResultSlot(mutableStateOf(null)),
            ),
            onMessage = { message, _, _ -> messages += message },
            onUndoable = { _, _, _ -> },
        )
        val resolveEntry: (NavKey) -> NavEntry<NavKey> = entryProvider { categoryEntries(bindings) }
        val entry: NavEntry<NavKey> = resolveEntry(route)
        composeRule.setContent { KoinIsolatedContext(graph) { EmmTheme { entry.Content() } } }
        composeRule.waitForIdle()
    }
}
