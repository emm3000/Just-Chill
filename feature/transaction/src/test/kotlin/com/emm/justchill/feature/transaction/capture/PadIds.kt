package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.UniqueIdProvider

internal class PadIds(private val prefix: String) : UniqueIdProvider {

    private var handedOut: Int = 0

    override val id: String
        get() = "$prefix-${++handedOut}"
}
