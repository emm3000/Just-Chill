package com.emm.justchill.feature.profile.phrase

import kotlin.test.Test
import kotlin.test.assertEquals

class AccountNamesLineTest {

    @Test
    fun `up to three accounts are all named`() {
        assertEquals("Yape", accountNamesLine(listOf("Yape")))
        assertEquals("Yape y Efectivo", accountNamesLine(listOf("Yape", "Efectivo")))
        assertEquals("Yape, Efectivo y BCP", accountNamesLine(listOf("Yape", "Efectivo", "BCP")))
    }

    @Test
    fun `from the fourth on the rest is counted`() {
        assertEquals("Yape, Efectivo y 2 más", accountNamesLine(listOf("Yape", "Efectivo", "BCP", "Plin")))
    }

    @Test
    fun `no account is said in words`() {
        assertEquals("Todavía no tienes ninguna", accountNamesLine(emptyList()))
    }

    @Test
    fun `a last name that sounds like y is joined with e`() {
        for (name: String in listOf("Interbank", "interbank", "Ícaro", "Hipotecario")) {
            assertEquals("Yape e $name", accountNamesLine(listOf("Yape", name)))
        }
    }

    @Test
    fun `a last name that starts with a diphthong keeps y`() {
        assertEquals("Yape y Hierro", accountNamesLine(listOf("Yape", "Hierro")))
    }
}
