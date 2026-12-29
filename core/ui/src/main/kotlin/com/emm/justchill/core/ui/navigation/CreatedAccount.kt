package com.emm.justchill.core.ui.navigation

import com.emm.justchill.core.domain.shared.AccountId

class CreatedAccount internal constructor(val accountId: AccountId, internal val receiver: String) {

    constructor(accountId: AccountId, receiver: FormAwaitingResultRoute) : this(accountId, receiver.toString())

    fun isFor(route: FormAwaitingResultRoute): Boolean = receiver == route.toString()
}
