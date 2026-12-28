package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.presentation.account.AccountSuggestion
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AccountsUiStateTest {

    @Test
    fun `the suggestions leave out what is already there`() {
        val lowercaseYape: Account = yape.copy(name = " yape")

        val names: List<String> =
            loadedWith(lowercaseYape to 0, cash to 0, bcp to 0).suggestions.map(AccountSuggestion::name)

        assertEquals(listOf("Plin", "Tarjeta de crédito", "Interbank", "BBVA", "Scotiabank"), names)
    }

    @Test
    fun `the last account is refused for being the last even with movements`() {
        assertEquals(AccountDeletion.RefusedToTheLast, editing(yape, loadedWith(yape to 3)).deletion)
    }

    @Test
    fun `one movement is enough to refuse a deletion`() {
        assertEquals(AccountDeletion.RefusedByMovements(1), editing(yape, loadedWith(yape to 1, cash to 0)).deletion)
    }

    @Test
    fun `an account with no movements can go while another is left`() {
        assertEquals(AccountDeletion.Allowed, editing(yape, loadedWith(yape to 0, cash to 1)).deletion)
    }

    @Test
    fun `an account opens with nothing to save`() {
        assertFalse(AccountEditorUi(yape).hasSomethingToSave)
        assertFalse(AccountEditorUi(yape).withTypedName("Yape ").hasSomethingToSave)
    }

    @Test
    fun `a new type alone is something to save`() {
        assertTrue(AccountEditorUi(yape).copy(type = AccountType.Bank).hasSomethingToSave)
    }

    @Test
    fun `a name of thirty letters fits`() {
        assertTrue(AccountEditorUi().canChangeName(from = "a".repeat(29), to = "a".repeat(30)))
    }

    @Test
    fun `a name of thirty one letters does not fit`() {
        assertFalse(AccountEditorUi().canChangeName(from = "a".repeat(30), to = "a".repeat(31)))
    }

    @Test
    fun `a longer name from an old copy can be shortened`() {
        assertTrue(AccountEditorUi().canChangeName(from = "a".repeat(50), to = "a".repeat(49)))
    }

    @Test
    fun `a longer name from an old copy can be saved as it is`() {
        val old: Account = Account(AccountId("old"), "a".repeat(50))

        assertTrue(AccountEditorUi(old).hasNameThatFits)
        assertFalse(AccountEditorUi(old).withTypedName("a".repeat(51)).hasNameThatFits)
    }

    @Test
    fun `a name told again keeps its problem`() {
        val taken: AccountEditorUi = AccountEditorUi(name = "Yape").withProblem(AccountEditorProblem.NameTaken)

        assertEquals(AccountEditorProblem.NameTaken, taken.withTypedName("Yape").problem)
    }

    private fun editing(account: Account, state: AccountsUiState): AccountsUiState =
        state.copy(editor = AccountEditorUi(account))
}
