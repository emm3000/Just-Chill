package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.cloud.CopyDecisionStore
import com.russhwolf.settings.Settings

class DefaultCopyDecisionStore(private val settings: Settings) : CopyDecisionStore {

    override fun hasKeptThisPhone(userId: String): Boolean =
        settings.getBoolean("$KEY_KEPT_THIS_PHONE_PREFIX$userId", false)

    override fun keepThisPhone(userId: String) {
        settings.putBoolean("$KEY_KEPT_THIS_PHONE_PREFIX$userId", true)
    }

    override fun isAwaitingDecision(userId: String): Boolean =
        settings.getBoolean("$KEY_AWAITING_DECISION_PREFIX$userId", false)

    override fun setAwaitingDecision(userId: String, isAwaiting: Boolean) {
        settings.putBoolean("$KEY_AWAITING_DECISION_PREFIX$userId", isAwaiting)
    }

    override fun namesWrittenHere(userId: String): Set<String> =
        settings.getStringOrNull("$KEY_NAMES_WRITTEN_HERE_PREFIX$userId")?.split(NAME_SEPARATOR).orEmpty().toSet()

    override fun rememberNameWrittenHere(userId: String, fileName: String) {
        settings.putString(
            "$KEY_NAMES_WRITTEN_HERE_PREFIX$userId",
            (namesWrittenHere(userId) + fileName).joinToString("$NAME_SEPARATOR"),
        )
    }

    override fun clear(userId: String) {
        settings.remove("$KEY_KEPT_THIS_PHONE_PREFIX$userId")
        settings.remove("$KEY_AWAITING_DECISION_PREFIX$userId")
        settings.remove("$KEY_NAMES_WRITTEN_HERE_PREFIX$userId")
    }

    private companion object {
        const val KEY_KEPT_THIS_PHONE_PREFIX: String = "backup_kept_this_phone_"
        const val KEY_AWAITING_DECISION_PREFIX: String = "backup_awaiting_decision_"
        const val KEY_NAMES_WRITTEN_HERE_PREFIX: String = "backup_names_written_here_"
        const val NAME_SEPARATOR: Char = '|'
    }
}
