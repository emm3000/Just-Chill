package com.emm.justchill.core.shortcuts

import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.Test

private const val FOOD_COMBO: String = "combo-3f1c-9ab2-Spend"
private const val BUS_COMBO: String = "combo-3f1c-77d0-Spend"
private const val LOANS: String = "loans"
private const val DISABLED_MESSAGE: String =
    "Este acceso ya no existe. Mantén presionado el ícono de la app y elige Gasto o Ingreso."

@RunWith(RobolectricTestRunner::class)
class ComboShortcutRetirementTest {

    private val launcher: ShortcutManager = mockk(relaxUnitFun = true) {
        every { dynamicShortcuts } returns emptyList()
        every { pinnedShortcuts } returns emptyList()
    }

    private val context: Context = object : ContextWrapper(RuntimeEnvironment.getApplication()) {
        override fun getSystemService(name: String): Any? =
            if (name == Context.SHORTCUT_SERVICE) launcher else super.getSystemService(name)
    }

    @Test
    fun `the combos in the launcher's menu are withdrawn`() {
        every { launcher.dynamicShortcuts } returns listOf(shortcut(FOOD_COMBO), shortcut(BUS_COMBO))

        ComboShortcutRetirement(context).retire()

        verify(exactly = 1) { launcher.removeDynamicShortcuts(listOf(FOOD_COMBO, BUS_COMBO)) }
    }

    @Test
    fun `a pinned combo is disabled with what to use in its place`() {
        every { launcher.pinnedShortcuts } returns listOf(shortcut(FOOD_COMBO))

        ComboShortcutRetirement(context).retire()

        verify(exactly = 1) { launcher.disableShortcuts(listOf(FOOD_COMBO), DISABLED_MESSAGE) }
    }

    @Test
    fun `a pinned Deudas is not disabled with the combos`() {
        every { launcher.pinnedShortcuts } returns listOf(shortcut(LOANS), shortcut(FOOD_COMBO))

        ComboShortcutRetirement(context).retire()

        verify(exactly = 1) { launcher.disableShortcuts(listOf(FOOD_COMBO), any()) }
    }

    @Test
    fun `a start after the retirement writes nothing`() {
        every { launcher.pinnedShortcuts } returns listOf(shortcut(LOANS), shortcut(FOOD_COMBO, isEnabled = false))

        ComboShortcutRetirement(context).retire()

        verify(exactly = 1) { launcher.pinnedShortcuts }
        verify(exactly = 0) { launcher.removeDynamicShortcuts(any()) }
        verify(exactly = 0) { launcher.disableShortcuts(any(), any()) }
    }

    private fun shortcut(shortcutId: String, isEnabled: Boolean = true): ShortcutInfo = mockk {
        every { id } returns shortcutId
        every { this@mockk.isEnabled } returns isEnabled
    }
}
