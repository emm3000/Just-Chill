package com.emm.justchill.feature.profile.privacy

import androidx.compose.ui.platform.UriHandler
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val PAGE: String = "https://example.com"

class FullPolicyTest {

    @Test
    fun `the page asked for is the one opened`() {
        val asked: MutableList<String> = mutableListOf()
        val browser: UriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                asked += uri
            }
        }

        assertTrue(browser.tryOpen(PAGE))

        assertEquals(listOf(PAGE), asked)
    }

    @Test
    fun `a phone with no browser is told, not crashed`() {
        val nothing: UriHandler = object : UriHandler {
            override fun openUri(uri: String): Unit = throw IllegalArgumentException("Can't open $uri.")
        }

        assertFalse(nothing.tryOpen(PAGE))
    }
}
