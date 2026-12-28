package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.AccountType

data class AccountSuggestion(val name: String, val type: AccountType)

internal val accountSuggestions: List<AccountSuggestion> = listOf(
    AccountSuggestion("Efectivo", AccountType.Cash),
    AccountSuggestion("Yape", AccountType.Wallet),
    AccountSuggestion("Plin", AccountType.Wallet),
    AccountSuggestion("Tarjeta de crédito", AccountType.CreditCard),
    AccountSuggestion("BCP", AccountType.Bank),
    AccountSuggestion("Interbank", AccountType.Bank),
    AccountSuggestion("BBVA", AccountType.Bank),
    AccountSuggestion("Scotiabank", AccountType.Bank),
)
