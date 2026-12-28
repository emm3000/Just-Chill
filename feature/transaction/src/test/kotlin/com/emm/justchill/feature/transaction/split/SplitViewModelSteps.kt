package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.split.PersonShare
import kotlinx.coroutines.flow.map
import kotlin.test.assertIs

internal val SplitSpendViewModel.splitting: SplitSpendPage.Splitting
    get() = assertIs<SplitSpendPage.Splitting>(state.value.page)

internal val SplitSpendViewModel.shareCents: List<Long>
    get() = splitting.split.shares.map { share: PersonShare -> share.amount.cents }

internal fun SplitSpendViewModel.type(vararg names: String) {
    names.forEach { name: String ->
        onIntent(SplitSpendIntent.NameTyped(name))
        onIntent(SplitSpendIntent.TypedPersonAdded)
    }
}

internal fun SplitSpendViewModel.changeShare(name: String, cents: Long) {
    onIntent(SplitSpendIntent.ShareClicked(name))
    onIntent(SplitSpendIntent.ShareTyped(Money(cents)))
}
