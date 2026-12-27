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

        assertEquals(unnamed, importReplacementText(""))
        assertEquals(unnamed, importReplacementText("  "))
    }
}
