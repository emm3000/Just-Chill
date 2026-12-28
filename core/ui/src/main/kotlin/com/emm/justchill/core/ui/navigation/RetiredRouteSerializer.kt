package com.emm.justchill.core.ui.navigation

import kotlinx.serialization.KSerializer
import kotlinx.serialization.encoding.Decoder

internal class RetiredRouteSerializer<T>(private val saved: KSerializer<T>, private val whenRetired: () -> T) :
    KSerializer<T> by saved {

    override fun deserialize(decoder: Decoder): T = try {
        saved.deserialize(decoder)
    } catch (_: ClassNotFoundException) {
        whenRetired()
    }
}
