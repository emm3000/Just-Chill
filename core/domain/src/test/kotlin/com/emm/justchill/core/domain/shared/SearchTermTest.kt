package com.emm.justchill.core.domain.shared

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SearchTermTest {

    @Test
    fun `an accented text matches its unaccented query with trailing space`() {
        assertTrue(SearchTerm("cafe ").isFoundIn("Café"))
    }

    @Test
    fun `a text matches an uppercase padded query it contains`() {
        assertTrue(SearchTerm("  SUPER ").isFoundIn("Supermercado"))
    }

    @Test
    fun `any text matches a blank query`() {
        assertTrue(SearchTerm("   ").isFoundIn("Taxi"))
        assertTrue(SearchTerm("").isFoundIn("Taxi"))
    }

    @Test
    fun `a text does not match a query it does not contain`() {
        assertFalse(SearchTerm("café").isFoundIn("Taxi"))
    }

    @Test
    fun `an acute accent matches its plain vowel`() {
        assertTrue(SearchTerm("cafe").isFoundIn("café"))
        assertTrue(SearchTerm("café").isFoundIn("cafe"))
    }

    @Test
    fun `a tilde ñ matches a plain n`() {
        assertTrue(SearchTerm("nino").isFoundIn("niño"))
        assertTrue(SearchTerm("niño").isFoundIn("nino"))
    }

    @Test
    fun `every accented lowercase vowel matches its plain vowel`() {
        assertTrue(SearchTerm("aeiou").isFoundIn("áéíóú"))
        assertTrue(SearchTerm("áéíóú").isFoundIn("aeiou"))
    }

    @Test
    fun `uppercase accented letters and Ñ match their plain lowercase`() {
        assertTrue(SearchTerm("aeiouun").isFoundIn("ÁÉÍÓÚÜÑ"))
        assertTrue(SearchTerm("ÁÉÍÓÚÜÑ").isFoundIn("aeiouun"))
    }

    @Test
    fun `a diaeresis ü matches a plain u`() {
        assertTrue(SearchTerm("pinguino").isFoundIn("pingüino"))
        assertTrue(SearchTerm("pingüino").isFoundIn("pinguino"))
    }
}
