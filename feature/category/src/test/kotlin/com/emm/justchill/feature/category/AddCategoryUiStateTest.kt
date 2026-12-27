package com.emm.justchill.feature.category

import kotlin.test.Test
import kotlin.test.assertEquals

class AddCategoryUiStateTest {

    @Test
    fun `a blank name asks for one on the save button`() {
        assertEquals("Escribe un nombre", AddCategoryUiState(name = "   ").saveLabel)
    }

    @Test
    fun `a typed name is quoted trimmed on the save button`() {
        assertEquals("Crear «Regalos»", AddCategoryUiState(name = "  Regalos ").saveLabel)
    }

    @Test
    fun `a long name is cut on the save button`() {
        val state: AddCategoryUiState = AddCategoryUiState(name = "Cuidado personal, salud y seguros")

        assertEquals("Crear «Cuidado personal, s…»", state.saveLabel)
    }

    @Test
    fun `a cut after a space leaves no gap on the save button`() {
        val state: AddCategoryUiState = AddCategoryUiState(name = "Cuidado personal y salud")

        assertEquals("Crear «Cuidado personal y…»", state.saveLabel)
    }

    @Test
    fun `a cut never leaves half an emoji on the save button`() {
        val state: AddCategoryUiState = AddCategoryUiState(name = "Supermercado super🛒 mes")

        assertEquals("Crear «Supermercado super…»", state.saveLabel)
    }

    @Test
    fun `a name that just fits is whole on the save button`() {
        assertEquals("Crear «Transporte escolares»", AddCategoryUiState(name = "Transporte escolares").saveLabel)
    }

    @Test
    fun `a blank name previews as a placeholder`() {
        val state: AddCategoryUiState = AddCategoryUiState(name = " ")

        assertEquals("Tu categoría" to true, state.previewName to state.isPreviewPlaceholder)
    }

    @Test
    fun `a typed name previews trimmed`() {
        val state: AddCategoryUiState = AddCategoryUiState(name = " Regalos ")

        assertEquals("Regalos" to false, state.previewName to state.isPreviewPlaceholder)
    }
}
