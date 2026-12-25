package com.emm.justchill.core.shortcuts

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.emm.justchill.MainActivity
import com.emm.justchill.R
import com.emm.justchill.feature.transaction.capture.GetSpendShortcutCombos
import com.emm.justchill.feature.transaction.capture.ShortcutCombo
import com.emm.justchill.shell.ACTION_ADD_TRANSACTION
import com.emm.justchill.shell.EXTRA_ACCOUNT_ID
import com.emm.justchill.shell.EXTRA_CATEGORY_ID
import com.emm.justchill.shell.EXTRA_TYPE

class ShortcutPublisher(private val context: Context, private val getShortcutCombos: GetSpendShortcutCombos) {

    suspend fun publish() {
        val shortcuts = getShortcutCombos().mapIndexed { rank, combo -> shortcutInfoFor(combo, rank) }
        ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
    }

    private fun shortcutInfoFor(combo: ShortcutCombo, rank: Int): ShortcutInfoCompat {
        val intent = Intent(context, MainActivity::class.java)
        intent.action = ACTION_ADD_TRANSACTION
        intent.putExtra(EXTRA_ACCOUNT_ID, combo.accountId)
        intent.putExtra(EXTRA_CATEGORY_ID, combo.categoryId)
        intent.putExtra(EXTRA_TYPE, combo.type)
        return ShortcutInfoCompat.Builder(context, "combo-${combo.accountId}-${combo.categoryId}-${combo.type}")
            .setShortLabel(combo.title)
            .setLongLabel(combo.subtitle)
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher_round))
            .setRank(rank)
            .setIntent(intent)
            .build()
    }
}
