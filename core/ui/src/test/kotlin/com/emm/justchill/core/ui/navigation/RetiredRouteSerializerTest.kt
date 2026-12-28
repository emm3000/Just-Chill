package com.emm.justchill.core.ui.navigation

import androidx.savedstate.SavedState
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encoding.Decoder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private const val START: String = "start"

@RunWith(RobolectricTestRunner::class)
class RetiredRouteSerializerTest {

    private val saved: SavedState = encodeToSavedState(String.serializer(), "pad")

    @Test
    fun `a route that still exists comes back as it was saved`() {
        assertEquals("pad", restoreWith(String.serializer()))
    }

    @Test
    fun `a route whose class is gone gives the start`() {
        assertEquals(START, restoreWith(failingWith(ClassNotFoundException("ManifestoRoute"))))
    }

    @Test
    fun `any other failure still surfaces`() {
        assertFailsWith<SerializationException> {
            restoreWith(failingWith(SerializationException("A field is missing")))
        }
    }

    private fun restoreWith(serializer: KSerializer<String>): String =
        decodeFromSavedState(RetiredRouteSerializer(serializer) { START }, saved)

    private fun failingWith(failure: Exception): KSerializer<String> =
        object : KSerializer<String> by String.serializer() {
            override fun deserialize(decoder: Decoder): String = throw failure
        }
}
