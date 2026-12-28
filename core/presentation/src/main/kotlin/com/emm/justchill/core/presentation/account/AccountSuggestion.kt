package com.emm.justchill.core.presentation.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.account.hasOneNamed

data class AccountSuggestion(val name: String, val type: AccountType)

val accountSuggestions: List<AccountSuggestion> = listOf(
    AccountSuggestion("Efectivo", AccountType.Cash),
    AccountSuggestion("Yape", AccountType.Wallet),
    AccountSuggestion("Plin", AccountType.Wallet),
    AccountSuggestion("Tarjeta de crédito", AccountType.CreditCard),
    AccountSuggestion("BCP", AccountType.Bank),
    AccountSuggestion("Interbank", AccountType.Bank),
    AccountSuggestion("BBVA", AccountType.Bank),
    AccountSuggestion("Scotiabank", AccountType.Bank),
)

fun suggestionsMissingFrom(accounts: List<Account>): List<AccountSuggestion> =
    accountSuggestions.filterNot { suggestion: AccountSuggestion -> accounts.hasOneNamed(suggestion.name) }
