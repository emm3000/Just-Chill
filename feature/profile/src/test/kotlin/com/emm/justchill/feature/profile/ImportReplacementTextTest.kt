package com.emm.justchill.feature.profile

import org.junit.Test
import kotlin.test.assertEquals

class ImportReplacementTextTest {

    @Test
    fun `the file is named whole when its name is short`() {
        assertEquals(
            "Esto va a borrar todo lo que tengas hoy y poner lo de «justchill-backup-2026-12-27.json».",
            importReplacementText("justchill-backup-2026-12-27.json"),
        )
    }

    @Test
    fun `a long name keeps its start and its end, where copies differ`() {
        assertEquals(
            "Esto va a borrar todo lo que tengas hoy y poner lo de «respaldo-de-la-app-de-gasto…-2026-12-27 (2).json».",
            importReplacementText("respaldo-de-la-app-de-gastos-del-telefono-viejo-2026-12-27 (2).json"),
        )
    }

    @Test
    fun `a name that carries a path is shown without its folders`() {
        assertEquals(
            "Esto va a borrar todo lo que tengas hoy y poner lo de «backup.json».",
            importReplacementText("Descargas/2026/backup.json"),
        )
    }

    @Test
    fun `a file that arrived without a name says so`() {
        val unnamed: String = "Esto va a borrar todo lo que tengas hoy y poner lo del archivo que elegiste, " +
            "que llegó sin nombre."

        assertEquals(unnamed, importReplacementText(null))
        assertEquals(unnamed, importReplacementText(""))
        assertEquals(unnamed, importReplacementText("  "))
    }

    @Test
    fun `line breaks inside a name do not make the dialog taller`() {
        assertEquals(
            "Esto va a borrar todo lo que tengas hoy y poner lo de «a b.json».",
            importReplacementText("a" + "\n\u2028".repeat(23) + "b.json"),
        )
    }

    @Test
    fun `marks that reorder or hide text are left out of a name`() {
        assertEquals(
            "Esto va a borrar todo lo que tengas hoy y poner lo de «gastosnosj.exe».",
            importReplacementText("gastos\u202Enosj\u200B.exe\u2069"),
        )
    }

    @Test
    fun `a name of nothing but marks and blanks counts as no name`() {
        assertEquals(importReplacementText(null), importReplacementText("\u200F\n\u00A0"))
    }

    @Test
    fun `shortening a name never cuts an emoji in two`() {
        val cat: String = "\uD83D\uDC31"

        assertEquals(
            "Esto va a borrar todo lo que tengas hoy y poner lo de «${cat.repeat(27)}…${cat.repeat(15)}.json».",
            importReplacementText(cat.repeat(60) + ".json"),
        )
    }

    @Test
    fun `an emoji made of several joined ones is shown whole`() {
        val family: String = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"

        assertEquals(
            "Esto va a borrar todo lo que tengas hoy y poner lo de «${family.repeat(27)}…${family.repeat(15)}.json».",
            importReplacementText(family.repeat(60) + ".json"),
        )
    }

    @Test
    fun `shortening a name keeps an accent on its letter`() {
        val letter: String = "e\u0301"

        assertEquals(
            "Esto va a borrar todo lo que tengas hoy y poner lo de «${letter.repeat(
                27,
            )}…${letter.repeat(15)}.json».",
            importReplacementText(letter.repeat(60) + ".json"),
        )
    }

    @Test
    fun `a name of nothing but joiners counts as no name`() {
        assertEquals(importReplacementText(null), importReplacementText("\u200D\u200D"))
    }
}
