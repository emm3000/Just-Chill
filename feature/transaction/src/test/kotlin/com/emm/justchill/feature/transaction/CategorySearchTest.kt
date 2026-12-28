package com.emm.justchill.feature.transaction

import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.feature.transaction.capture.coffee
import com.emm.justchill.feature.transaction.capture.market
import com.emm.justchill.feature.transaction.capture.taxi
import org.junit.Test
import kotlin.test.assertEquals

class CategorySearchTest {

    private val categories: List<SelectableCategory> = listOf(market, taxi, coffee)

    @Test
    fun `a search ignores accents, case and stray spaces`() {
        assertEquals(listOf(coffee), categories.matching("cafe "))
        assertEquals(listOf(market), categories.matching("  SUPER "))
    }

    @Test
    fun `a blank search matches every category in catalog order`() {
        assertEquals(categories, categories.matching("   "))
    }
}
