package com.emm.justchill.core.ui.navigation

import com.emm.justchill.core.presentation.category.SelectableCategory

class CreatedCategory internal constructor(val category: SelectableCategory, internal val receiver: String) {

    constructor(category: SelectableCategory, receiver: CaptureRoute) : this(category, receiver.toString())

    fun isFor(route: CaptureRoute): Boolean = receiver == route.toString()
}
