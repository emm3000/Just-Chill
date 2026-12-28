package com.emm.justchill.core.ui.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.serializer

@OptIn(InternalSerializationApi::class)
internal class SavedRouteSerializer<T : NavKey>(private val routeType: Class<T>) : NavKeySerializer<T>() {

    override fun deserialize(decoder: Decoder): T = decoder.decodeStructure(descriptor) {
        val className: String = decodeStringElement(descriptor, decodeElementIndex(descriptor))
        val savedClass: Class<*> = Class.forName(className, false, routeType.classLoader)
        if (!routeType.isAssignableFrom(savedClass)) {
            throw ClassNotFoundException("$className is not a ${routeType.simpleName}")
        }
        val route: Any = decodeSerializableElement(
            descriptor,
            decodeElementIndex(descriptor),
            savedClass.kotlin.serializer(),
        )
        routeType.cast(route) as T
    }
}
