package com.emm.justchill.core.presentation.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.shared.AccountId
import kotlin.test.Test
import kotlin.test.assertEquals

class AccountSuggestionTest {

    @Test
    fun `an account written another way is not suggested again`() {
        val stored: List<Account> = listOf(Account(AccountId("yape"), " yape"), Account(AccountId("bcp"), "Bcp"))

        val offered: List<String> = suggestionsMissingFrom(stored).map(AccountSuggestion::name)

        assertEquals(listOf("Efectivo", "Plin", "Tarjeta de crédito", "Interbank", "BBVA", "Scotiabank"), offered)
    }
}
