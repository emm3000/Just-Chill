package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.ComboOccurrences
import com.emm.justchill.core.database.TopUsedCombos
import com.emm.justchill.core.database.shared.enumValueOrNull
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.ComboOccurrence
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.TransactionType

fun TopUsedCombos.toDomainOrNull(): FrequentCombo? {
    val parsedType: TransactionType = enumValueOrNull<TransactionType>(type) ?: return null
    return FrequentCombo(accountId = AccountId(accountId), categoryId = CategoryId(categoryId), type = parsedType)
}

fun ComboOccurrences.toDomainOrNull(): ComboOccurrence? {
    val parsedType: TransactionType = enumValueOrNull<TransactionType>(type) ?: return null
    return ComboOccurrence(
        accountId = AccountId(accountId),
        categoryId = CategoryId(categoryId),
        type = parsedType,
        amount = Money(amount),
        occurredAt = occurredAt,
    )
}
