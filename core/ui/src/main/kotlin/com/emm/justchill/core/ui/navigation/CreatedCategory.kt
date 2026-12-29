package com.emm.justchill.core.ui.navigation

import com.emm.justchill.core.presentation.category.SelectableCategory

class CreatedCategory internal constructor(val category: SelectableCategory, internal val receiver: String) {

    constructor(category: SelectableCategory, receiver: FormAwaitingResultRoute) : this(category, receiver.toString())

    fun isFor(route: FormAwaitingResultRoute): Boolean = receiver == route.toString()
}
