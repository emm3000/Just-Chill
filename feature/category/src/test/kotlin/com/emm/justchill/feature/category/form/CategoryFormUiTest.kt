package com.emm.justchill.feature.category.form

import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.presentation.category.CategoryIcon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CategoryFormUiTest {

    private val form = CategoryFormUi(start = CategoryUpdate(name = "Comida", icon = "food", color = "orange"))

    @Test
    fun `an untouched form has no changes`() {
        assertFalse(form.hasChanges)
    }

    @Test
    fun `outer spaces are not a change`() {
        assertFalse(form.after(CategoryFormChange.NameTyped(" Comida ")).hasChanges)
    }

    @Test
    fun `a name, a colour or an icon is a change`() {
        assertTrue(form.after(CategoryFormChange.NameTyped("Comidas")).hasChanges)
        assertTrue(form.after(CategoryFormChange.ColorPicked("red")).hasChanges)
        assertTrue(form.after(CategoryFormChange.IconPicked("taxi")).hasChanges)
    }

    @Test
    fun `picking the first colour again is no change`() {
        val picked: CategoryFormUi = form.after(CategoryFormChange.ColorPicked("red"))

        assertFalse(picked.after(CategoryFormChange.ColorPicked("orange")).hasChanges)
    }

    @Test
    fun `a look outside the catalog is kept when only the name changes`() {
        val old = CategoryFormUi(start = CategoryUpdate(name = "Vieja", icon = "fax", color = "catGraphite"))

        val edited: CategoryUpdate = old.after(CategoryFormChange.NameTyped("Antigua")).edited

        assertEquals(CategoryUpdate(name = "Antigua", icon = "fax", color = "catGraphite"), edited)
    }

    @Test
    fun `what was not touched follows the ledger`() {
        val typed: CategoryFormUi = form.after(CategoryFormChange.NameTyped("Almuerzos"))

        val followed: CategoryFormUi = typed.withStart(form.start.copy(name = "Cena", color = "red"))

        assertEquals("Almuerzos", followed.name)
        assertEquals("red", followed.colorId)
    }

    @Test
    fun `an untouched name that the ledger changes is a rewrite`() {
        val renamed: CategoryFormUi = form.withStart(form.start.copy(name = "Cena"))

        assertEquals("Cena", renamed.name)
        assertEquals(1, renamed.rewriteCount)
    }

    @Test
    fun `a typed name is not rewritten by the ledger`() {
        val typed: CategoryFormUi = form.after(CategoryFormChange.NameTyped("Almuerzos"))

        assertEquals(0, typed.withStart(form.start.copy(name = "Cena")).rewriteCount)
    }

    @Test
    fun `the preview stands in for a name until one is written`() {
        assertEquals("Tu categoría", form.after(CategoryFormChange.NameTyped(" ")).previewName)
        assertEquals("Almuerzos", form.after(CategoryFormChange.NameTyped(" Almuerzos ")).previewName)
    }

    @Test
    fun `the icons open on the one the category has`() {
        val last: CategoryIcon = AppIconCatalog.catalog.last()
        val saved: CategoryFormUi = form.copy(start = form.start.copy(icon = last.id))

        assertNotEquals(last, AppIconCatalog.catalog.first())
        assertEquals(last, saved.offeredIcons.first())
        assertEquals(AppIconCatalog.catalog.toSet(), saved.offeredIcons.toSet())
    }

    @Test
    fun `picking an icon moves none of them`() {
        val picked: CategoryFormUi = form.after(CategoryFormChange.IconPicked("taxi"))

        assertEquals(form.offeredIcons, picked.offeredIcons)
    }

    @Test
    fun `a search with no words offers every icon`() {
        val opened: CategoryFormUi = form.after(CategoryFormChange.IconSearchOpened)

        assertEquals(AppIconCatalog.catalog.size, opened.offeredIcons.size)
        assertEquals("", opened.iconQuery)
    }

    @Test
    fun `closing the search forgets its words`() {
        val none: CategoryFormUi = form.copy(iconQuery = "").after(CategoryFormChange.IconQueryTyped("dinosaurio"))
        assertEquals(emptyList(), none.offeredIcons)

        val closed: CategoryFormUi = none.after(CategoryFormChange.IconSearchClosed)

        assertNull(closed.iconQuery)
        assertEquals(AppIconCatalog.catalog.size, closed.offeredIcons.size)
    }

    @Test
    fun `typing clears the failure without restarting its count`() {
        val failed: CategoryFormUi =
            form.copy(saving = WriteAttempt().started().failedWith(CategoryWriteFailure.NameRepeated))

        val typed: CategoryFormUi = failed.after(CategoryFormChange.NameTyped("Almuerzos"))

        assertNull(typed.saving.failure)
        assertEquals(1, typed.saving.failureCount)
    }

    @Test
    fun `nothing is picked while it is being saved`() {
        val saving: CategoryFormUi = form.copy(saving = WriteAttempt().started())

        assertEquals(saving, saving.after(CategoryFormChange.IconPicked("taxi")))
        assertEquals(saving, saving.after(CategoryFormChange.ColorPicked("red")))
    }

    @Test
    fun `the copy of the name follows its field while it is being saved`() {
        val saving: CategoryFormUi = form.copy(saving = WriteAttempt().started())

        val undone: CategoryFormUi = saving.after(CategoryFormChange.NameTyped("Almuerzos"))

        assertEquals("Almuerzos", undone.name)
        assertTrue(undone.saving.isRunning)
    }

    @Test
    fun `the copy of the search follows its field while it is being saved`() {
        val saving: CategoryFormUi = form.copy(iconQuery = "per", saving = WriteAttempt().started())

        assertEquals("perro", saving.after(CategoryFormChange.IconQueryTyped("perro")).iconQuery)
    }

    @Test
    fun `a name told again keeps its failure`() {
        val failed: CategoryFormUi = form.copy(saving = WriteAttempt().failedWith(CategoryWriteFailure.NameRepeated))

        assertEquals(failed, failed.after(CategoryFormChange.NameTyped("Comida")))
    }

    @Test
    fun `words that arrive after the search closed do not open it`() {
        assertNull(form.after(CategoryFormChange.IconQueryTyped("perro")).iconQuery)
    }
}
