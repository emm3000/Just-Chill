package com.emm.justchill.shell

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.database.transaction.DefaultTransactionRepository
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val FOOD_CHIP: String = "Guardar S/\u00A018.00 en Comida"
private const val BUS_CHIP: String = "Guardar S/\u00A018.00 en Transporte"
private const val ALREADY_NOTED: String = "Ya lo habías anotado. Toca para anotar otro"
private val TIME_TO_READ_THE_WORDS: Duration = Duration.ofSeconds(2)

@RunWith(RobolectricTestRunner::class)
class RepeatedSaveTest {

    private val firstWrite: HeldAnswer = HeldAnswer()
    private var now: Instant = Instant.parse("2026-08-15T15:00:00Z")
    private val clock: Clock = object : Clock {
        override fun now(): Instant = now
    }

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<Clock> { clock }
            factory<TransactionRepository> {
                HeldTransactionRepository(stored = DefaultTransactionRepository(get()), answer = firstWrite)
            }
        },
    )

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    @Before
    fun fillTheLedger(): Unit = runBlocking {
        host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape"))
        val food = CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend)
        host.get<CategoryRepository>().create(food)
        host.get<CategoryRepository>().create(food.copy(categoryId = CategoryId("bus"), name = "Transporte"))
    }

    @Test
    fun `a tap repeated after dying during the write leaves one movement that can be taken back`() {
        dieAfterTheFirstWrite()

        composeRule.tapOnceDrawn(hasContentDescription(BUS_CHIP))
        composeRule.waitUntilDrawn(hasText("Guardaste S/\u00A018.00 en Transporte"))
        assertEquals(listOf<CategoryId?>(CategoryId("bus")), movements().map(Transaction::categoryId))

        composeRule.tapOnceDrawn(hasText("Deshacer"))
        composeRule.waitUntil(HOST_WAIT_MILLIS) {
            composeRule.waitForIdle()
            movements().isEmpty()
        }
    }

    @Test
    fun `a tap repeated over an edited movement leaves the edit`() {
        dieAfterTheFirstWrite()
        val edited: Transaction = editTheMovement()

        repeatTheTap()

        assertEquals(listOf(edited), movements())
    }

    @Test
    fun `a tap repeated over a deleted movement does not bring it back`() {
        dieAfterTheFirstWrite()
        deleteTheMovement()

        repeatTheTap()

        assertEquals(emptyList(), movements())
    }

    @Test
    fun `the tap after being told notes another movement`() {
        dieAfterTheFirstWrite()
        val edited: Transaction = editTheMovement()
        repeatTheTap()
        composeRule.runOnUiThread { shadowOf(Looper.getMainLooper()).idleFor(TIME_TO_READ_THE_WORDS) }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(FOOD_CHIP).performClick()
        composeRule.waitUntil(HOST_WAIT_MILLIS) {
            composeRule.waitForIdle()
            movements().size == 2
        }

        assertEquals(setOf(edited.amount, Money(1_800L)), movements().map(Transaction::amount).toSet())
    }

    private fun repeatTheTap() {
        composeRule.tapOnceDrawn(hasContentDescription(FOOD_CHIP))
        composeRule.waitUntilDrawn(hasText(ALREADY_NOTED))
    }

    private fun dieAfterTheFirstWrite() {
        openApp()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Con qué: Yape"))
        composeRule.onNodeWithContentDescription("1").performClick()
        composeRule.onNodeWithContentDescription("8").performClick()
        composeRule.tapOnceDrawn(hasContentDescription(FOOD_CHIP))
        composeRule.waitUntil(HOST_WAIT_MILLIS) {
            composeRule.waitForIdle()
            firstWrite.isAwaited
        }
        assertEquals(1, movements().size)

        composeRule.activityRule.scenario.onActivity { activity -> activity.viewModelStore.clear() }
        composeRule.activityRule.scenario.recreate()
        firstWrite.release()
        now += 1.minutes
        openApp()
    }

    private fun editTheMovement(): Transaction = runBlocking {
        val saved: Transaction = movements().single()
        val edit = TransactionUpdate(
            type = saved.type,
            amount = Money(2_500L),
            description = "Editado",
            accountId = saved.accountId,
            categoryId = saved.categoryId,
            occurredAt = saved.occurredAt,
        )
        host.get<TransactionRepository>().update(saved.transactionId, edit)
        movements().single()
    }

    private fun deleteTheMovement(): Unit = runBlocking {
        host.get<TransactionUndoRepository>().deleteWithUndo(movements().single().transactionId)
    }

    private fun movements(): List<Transaction> = runBlocking {
        host.get<TransactionRepository>().allInRange("2026-01-01", "2027-01-01").first()
    }

    private fun openApp() {
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        }
    }
}
