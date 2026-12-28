package com.emm.justchill.core.domain.shared.backup.preview

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot

class LedgerSeeds(private val generations: List<LedgerSeed>) {

    private val seededAccounts: Set<Account> = generations.flatMapTo(mutableSetOf()) { it.accounts }
    private val seededCategories: Set<Category> = generations.flatMapTo(mutableSetOf()) { it.categories }

    fun isUntouched(ledger: LocalSnapshot): Boolean {
        val rowsAsTheyAre = LedgerSeed(ledger.accounts.toSet(), ledger.categories.toSet())
        return ledger.transactions.isEmpty() &&
            ledger.loans.isEmpty() &&
            ledger.monthsThatSetLimit().isEmpty() &&
            rowsAsTheyAre in generations
    }

    fun accountsMadeByHandIn(ledger: LocalSnapshot): List<Account> = ledger.accounts.filter { it !in seededAccounts }

    fun categoriesMadeByHandIn(ledger: LocalSnapshot): List<Category> =
        ledger.categories.filter { it !in seededCategories }
}
