package com.emm.justchill.core.ui.navigation

import com.emm.justchill.core.presentation.category.SelectableCategory

class CreatedCategory internal constructor(val category: SelectableCategory, internal val savedReceiver: String) {

    constructor(category: SelectableCategory, receiver: FormAwaitingResultRoute) : this(
        category,
        receiver.asSavedText(),
    )

    fun isFor(route: FormAwaitingResultRoute): Boolean = savedReceiver == route.asSavedText()
}
