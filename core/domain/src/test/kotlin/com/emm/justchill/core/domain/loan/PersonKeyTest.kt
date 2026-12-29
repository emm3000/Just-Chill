package com.emm.justchill.core.domain.loan

import org.junit.Test
import kotlin.test.assertEquals

class PersonKeyTest {

    @Test
    fun `an accented Peruvian surname keys the same as its plain spelling`() {
        assertEquals(personKey("Juan Pérez"), personKey("juan perez"))
    }

    @Test
    fun `ñ folds to n so Muñoz and Munoz key the same`() {
        assertEquals(personKey("Muñoz"), personKey("Munoz"))
    }

    @Test
    fun `internal whitespace runs collapse to a single space`() {
        assertEquals("juan perez", personKey("Juan   Pérez"))
    }

    @Test
    fun `leading and trailing whitespace is trimmed`() {
        assertEquals("juan perez", personKey("  Juan Pérez  "))
    }

    @Test
    fun `a decomposed NFD surname keys the same as its precomposed and unaccented spellings`() {
        val decomposed: String = "Pe\u0301rez"

        assertEquals(personKey("Pérez"), personKey(decomposed))
        assertEquals(personKey("Perez"), personKey(decomposed))
    }

    @Test
    fun `Tú names the reader, however it is spelled`() {
        listOf("Tú", "tu", "TÚ", "  Tú ", "Tu\u0301").forEach { spelling: String ->
            assertEquals(true, namesTheReader(spelling), spelling)
        }
    }

    @Test
    fun `a name that only contains Tú is another person`() {
        listOf("", "Tulio", "Tú Quispe", "Arturo").forEach { name: String ->
            assertEquals(false, namesTheReader(name), name)
        }
    }
}
