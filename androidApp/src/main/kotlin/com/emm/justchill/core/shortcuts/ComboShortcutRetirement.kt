package com.emm.justchill.core.shortcuts

import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import com.emm.justchill.R

private const val COMBO_ID_PREFIX: String = "combo-"

class ComboShortcutRetirement(private val context: Context) {

    fun retire() {
        val launcher: ShortcutManager = context.getSystemService(ShortcutManager::class.java) ?: return
        withdrawFromTheMenu(launcher)
        disablePinned(launcher)
    }

    private fun withdrawFromTheMenu(launcher: ShortcutManager) {
        val comboIds: List<String> = launcher.dynamicShortcuts.comboIds()
        if (comboIds.isEmpty()) return
        launcher.removeDynamicShortcuts(comboIds)
    }

    private fun disablePinned(launcher: ShortcutManager) {
        val comboIds: List<String> = launcher.pinnedShortcuts.filter(ShortcutInfo::isEnabled).comboIds()
        if (comboIds.isEmpty()) return
        launcher.disableShortcuts(comboIds, context.getString(R.string.combo_shortcut_disabled))
    }

    private fun List<ShortcutInfo>.comboIds(): List<String> =
        map(ShortcutInfo::getId).filter { id -> id.startsWith(COMBO_ID_PREFIX) }
}
