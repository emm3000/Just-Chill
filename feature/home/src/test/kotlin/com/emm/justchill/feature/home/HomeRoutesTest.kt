package com.emm.justchill.feature.home

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.runtime.serialization.NavKeySerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeRoutesTest {

    @Test
    fun `the page comes back when the process is restored`() {
        val serializer: KSerializer<NavBackStack<NavKey>> =
            NavBackStackSerializer(elementSerializer = NavKeySerializer())

        val saved: String = Json.encodeToString(serializer, NavBackStack<NavKey>(HomeRoute))

        assertEquals(listOf<NavKey>(HomeRoute), Json.decodeFromString(serializer, saved).toList())
    }

    @Test
    fun `the registry holds the page`() {
        assertEquals(listOf(HomeRoute::class), homeRoutes)
    }
}
