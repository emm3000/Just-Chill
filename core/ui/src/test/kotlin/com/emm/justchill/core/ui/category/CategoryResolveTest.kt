package com.emm.justchill.core.ui.category

import com.emm.justchill.core.presentation.category.selectableColorIds
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.TagHue
import com.emm.justchill.core.ui.theme.emmDarkColors
import kotlin.test.Test
import kotlin.test.assertEquals

class CategoryResolveTest {

    private val colors: EmmColors = emmDarkColors

    private val categoryHues: Map<String, TagHue> = mapOf(
        "orange" to colors.orange,
        "green" to colors.green,
        "blue" to colors.blue,
        "teal" to colors.teal,
        "purple" to colors.purple,
        "red" to colors.red,
        "pink" to colors.pink,
        "yellow" to colors.yellow,
        "brown" to colors.brown,
        "gray" to colors.gray,
    )

    @Test
    fun `offers one id per category hue`() {
        assertEquals(categoryHues.keys, selectableColorIds.toSet())
        assertEquals(categoryHues.size, selectableColorIds.size)
    }

    @Test
    fun `every colour id a stored category can carry resolves to the hue of its name`() {
        categoryHues.forEach { (id: String, hue: TagHue) -> assertEquals(hue, colors.resolvedHue(id), id) }
    }

    @Test
    fun `an unknown id falls back to gray`() {
        assertEquals(colors.gray, colors.resolvedHue("chartreuse"))
    }

    @Test
    fun `a missing id falls back to gray`() {
        assertEquals(colors.gray, colors.resolvedHue(null))
    }
}
