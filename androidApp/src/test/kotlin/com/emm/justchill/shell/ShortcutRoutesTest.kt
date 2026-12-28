package com.emm.justchill.shell

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.feature.loan.LoansRoute
import com.emm.justchill.feature.transaction.AddTransactionRoute
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShortcutRoutesTest {

    @Test
    fun `the loans shortcut action maps to LoansRoute`() {
        assertEquals(LoansRoute, routeForShortcutAction(ShortcutIntent(action = ACTION_OPEN_LOANS)))
    }

    @Test
    fun `a null action maps to no route`() {
        assertNull(routeForShortcutAction(ShortcutIntent(action = null)))
    }

    @Test
    fun `an unknown action maps to no route`() {
        assertNull(routeForShortcutAction(ShortcutIntent(action = "android.intent.action.VIEW")))
    }

    @Test
    fun `a type on the loans action is ignored`() {
        assertEquals(LoansRoute, routeForShortcutAction(ShortcutIntent(action = ACTION_OPEN_LOANS, type = "Income")))
    }

    @Test
    fun `the income shortcut maps to the pad on income`() {
        val income = ShortcutIntent(action = ACTION_ADD_TRANSACTION, type = "Income")
        assertEquals(AddTransactionRoute(preselectedType = TransactionType.Income), routeForShortcutAction(income))
    }

    @Test
    fun `the spend shortcut maps to the pad on spend`() {
        val spend = ShortcutIntent(action = ACTION_ADD_TRANSACTION, type = "Spend")
        assertEquals(AddTransactionRoute(preselectedType = TransactionType.Spend), routeForShortcutAction(spend))
    }

    @Test
    fun `the add-transaction action with a garbage type leaves the type to the pad`() {
        val shortcut = ShortcutIntent(action = ACTION_ADD_TRANSACTION, type = "not-a-real-type")
        assertEquals(AddTransactionRoute(), routeForShortcutAction(shortcut))
    }
}
