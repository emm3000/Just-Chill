package com.emm.justchill.core.presentation.loan

import kotlin.test.Test
import kotlin.test.assertEquals

class PersonInitialTest {

    @Test
    fun `the initial is the first letter in upper case`() {
        assertEquals("Á", personInitial("ángel Torres"))
    }

    @Test
    fun `spaces before the name are not its initial`() {
        assertEquals("L", personInitial("  Luis"))
    }

    @Test
    fun `a name that starts with an emoji keeps it whole`() {
        assertEquals("\uD83D\uDC36", personInitial("\uD83D\uDC36 Firulais"))
    }

    @Test
    fun `a blank name has no initial`() {
        assertEquals("", personInitial("  "))
    }
}
