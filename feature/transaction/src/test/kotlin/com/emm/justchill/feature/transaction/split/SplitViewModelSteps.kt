package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.split.PersonShare
import kotlin.test.assertIs

internal val SplitSpendViewModel.splitting: SplitSpendPage.Splitting
    get() = assertIs<SplitSpendPage.Splitting>(state.value.page)

internal val SplitSpendViewModel.shareCents: List<Long>
    get() = splitting.split.shares.map { share: PersonShare -> share.amount.cents }

internal fun SplitSpendViewModel.type(vararg names: String) {
    names.forEach { name: String ->
        typeName(name)
        addTyped(name)
    }
}

internal fun SplitSpendViewModel.typeName(name: String) {
    onIntent(SplitSpendIntent.NameTyped(name, splitting.typed.rewriteCount))
}

internal fun SplitSpendViewModel.addTyped(name: String) {
    onIntent(SplitSpendIntent.TypedPersonAdded(name, splitting.typed.rewriteCount))
}

internal fun SplitSpendViewModel.changeShare(name: String, cents: Long) {
    onIntent(SplitSpendIntent.ShareClicked(name))
    onIntent(SplitSpendIntent.ShareTyped(Money(cents)))
}
