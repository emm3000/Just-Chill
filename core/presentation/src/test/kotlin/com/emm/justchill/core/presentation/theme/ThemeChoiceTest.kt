package com.emm.justchill.core.presentation.theme

import org.junit.Test
import kotlin.test.assertEquals

class ThemeChoiceTest {

    @Test
    fun `Oscuro stays dark whatever the phone does`() {
        assertEquals(listOf(true, true), ThemeChoice.Dark.onLightThenDarkPhone())
    }

    @Test
    fun `Claro stays light whatever the phone does`() {
        assertEquals(listOf(false, false), ThemeChoice.Light.onLightThenDarkPhone())
    }

    @Test
    fun `Como el teléfono is what the phone is`() {
        assertEquals(listOf(false, true), ThemeChoice.Phone.onLightThenDarkPhone())
    }

    private fun ThemeChoice.onLightThenDarkPhone(): List<Boolean> =
        listOf(false, true).map { isPhoneDark: Boolean -> isDark(isPhoneDark) }
}
