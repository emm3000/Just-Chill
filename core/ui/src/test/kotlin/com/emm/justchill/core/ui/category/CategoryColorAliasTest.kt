package com.emm.justchill.core.ui.category

import androidx.compose.ui.graphics.Color
import com.emm.justchill.core.presentation.category.selectableColorIds
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.emmDarkColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CategoryColorAliasTest {

    private val colors: EmmColors = emmDarkColors

    private val categoryTokens: Set<Color> = setOf(
        colors.slate.ink,
        colors.sage.ink,
        colors.terracotta.ink,
        colors.mauve.ink,
        colors.ochre.ink,
        colors.graphite.ink,
    )

    @Test
    fun `offers one id per category token`() {
        assertEquals(categoryTokens.size, selectableColorIds.size)
        assertEquals(categoryTokens, selectableColorIds.map(colors::resolvedColor).toSet())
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
            assertTrue(colors.resolvedColor(id) in categoryTokens, id)
        }
    }

    @Test
    fun `resolves the legacy ids to the token they alias`() {
        assertEquals(colors.ochre.ink, colors.resolvedColor("yellow"))
        assertEquals(colors.sage.ink, colors.resolvedColor("teal"))
        assertEquals(colors.mauve.ink, colors.resolvedColor("pink"))
        assertEquals(colors.terracotta.ink, colors.resolvedColor("brown"))
    }

    @Test
    fun `falls back to graphite for an unknown or missing id`() {
        assertEquals(colors.graphite.ink, colors.resolvedColor("chartreuse"))
        assertEquals(colors.graphite.ink, colors.resolvedColor(null))
    }
}
