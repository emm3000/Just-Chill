package com.emm.justchill.core.ui.category

import com.emm.justchill.core.presentation.category.selectableColorIds
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.TagHue
import com.emm.justchill.core.ui.theme.emmDarkColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CategoryColorAliasTest {

    private val colors: EmmColors = emmDarkColors

    private val categoryHues: Set<TagHue> = setOf(
        colors.slate,
        colors.sage,
        colors.terracotta,
        colors.mauve,
        colors.ochre,
        colors.graphite,
    )

    @Test
    fun `offers one id per category hue`() {
        assertEquals(categoryHues.size, selectableColorIds.size)
        assertEquals(categoryHues, selectableColorIds.map(colors::resolvedHue).toSet())
    }

    @Test
    fun `resolves every colour id a stored category can carry`() {
        val storedIds: List<String> = listOf(
            "blue",
            "green",
            "red",
            "purple",
            "orange",
            "gray",
            "yellow",
            "teal",
            "pink",
            "brown",
        )
        storedIds.forEach { id: String ->
            assertTrue(colors.resolvedHue(id) in categoryHues, id)
        }
    }

    @Test
    fun `resolves the legacy ids to the hue they alias`() {
        assertEquals(colors.ochre, colors.resolvedHue("yellow"))
        assertEquals(colors.sage, colors.resolvedHue("teal"))
        assertEquals(colors.mauve, colors.resolvedHue("pink"))
        assertEquals(colors.terracotta, colors.resolvedHue("brown"))
    }

    @Test
    fun `falls back to graphite for an unknown or missing id`() {
        assertEquals(colors.graphite, colors.resolvedHue("chartreuse"))
        assertEquals(colors.graphite, colors.resolvedHue(null))
    }
}
