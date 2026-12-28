package com.emm.justchill.feature.profile

import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileMessageCopyTest {

    @Test
    fun `a saved copy says it is kept`() {
        assertEquals("Listo, tu copia quedó guardada.", ProfileMessage.ExportDone.toText())
    }

    @Test
    fun `a copy that was not saved asks to try again`() {
        assertEquals("No pudimos guardar tu copia. Prueba otra vez.", ProfileMessage.ExportFailed.toText())
    }

    @Test
    fun `a copy cut halfway says the file is no copy`() {
        assertEquals(
            "El archivo quedó incompleto y no sirve como copia. Guárdala otra vez.",
            ProfileMessage.ExportIncomplete.toText(),
        )
    }

    @Test
    fun `a table that was not built asks to try again`() {
        assertEquals("No pudimos armar la tabla. Prueba otra vez.", ProfileMessage.CsvExportFailed.toText())
    }

    @Test
    fun `a copy that could not be brought says nothing changed`() {
        assertEquals("No pudimos traer la copia. Lo de este teléfono no cambió.", ProfileMessage.ImportFailed.toText())
    }

    @Test
    fun `a refused operation asks to wait for the running one`() {
        assertEquals("Espera a que termine la operación en curso.", ProfileMessage.OperationInProgress.toText())
    }

    @Test
    fun `each session notice says the data stays on the phone`() {
        assertEquals("Sesión cerrada. Tus datos siguen en este teléfono.", ProfileMessage.SessionClosed.toText())
        assertEquals(
            "Sesión cerrada acá; no llegué al servidor, así que tu acceso remoto sigue activo hasta " +
                "que expire. Cierra sesión con internet para cortarlo. Tus datos siguen en este teléfono.",
            ProfileMessage.SessionClosedLocallyOnly.toText(),
        )
        assertEquals("Cuenta eliminada. Tus datos siguen en este teléfono.", ProfileMessage.AccountDeleted.toText())
    }
}
