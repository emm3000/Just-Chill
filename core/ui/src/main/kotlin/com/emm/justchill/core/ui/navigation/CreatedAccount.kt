package com.emm.justchill.core.ui.navigation

import com.emm.justchill.core.domain.shared.AccountId

class CreatedAccount internal constructor(val accountId: AccountId, internal val savedReceiver: String) {

    constructor(accountId: AccountId, receiver: FormAwaitingResultRoute) : this(accountId, receiver.asSavedText())

    fun isFor(route: FormAwaitingResultRoute): Boolean = savedReceiver == route.asSavedText()
}
