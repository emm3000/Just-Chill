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

    override fun copiesSettledUntil(userId: String): Long? =
        settings.getLongOrNull("$KEY_COPIES_SETTLED_UNTIL_PREFIX$userId")

    override fun settleCopiesUntil(userId: String, epochMillis: Long) {
        val settledUntil: Long = maxOf(epochMillis, copiesSettledUntil(userId) ?: epochMillis)
        settings.putLong("$KEY_COPIES_SETTLED_UNTIL_PREFIX$userId", settledUntil)
    }

    override fun isAnotherPhoneWriting(userId: String): Boolean =
        settings.getBoolean("$KEY_ANOTHER_PHONE_WRITING_PREFIX$userId", false)

    override fun setAnotherPhoneWriting(userId: String, isWriting: Boolean) {
        settings.putBoolean("$KEY_ANOTHER_PHONE_WRITING_PREFIX$userId", isWriting)
    }

    override fun clear(userId: String) {
        settings.remove("$KEY_KEPT_THIS_PHONE_PREFIX$userId")
        settings.remove("$KEY_AWAITING_DECISION_PREFIX$userId")
        settings.remove("$KEY_NAMES_WRITTEN_HERE_PREFIX$userId")
        settings.remove("$KEY_COPIES_SETTLED_UNTIL_PREFIX$userId")
        settings.remove("$KEY_ANOTHER_PHONE_WRITING_PREFIX$userId")
    }

    private companion object {
        const val KEY_KEPT_THIS_PHONE_PREFIX: String = "backup_kept_this_phone_"
        const val KEY_AWAITING_DECISION_PREFIX: String = "backup_awaiting_decision_"
        const val KEY_NAMES_WRITTEN_HERE_PREFIX: String = "backup_names_written_here_"
        const val KEY_COPIES_SETTLED_UNTIL_PREFIX: String = "backup_copies_settled_until_"
        const val KEY_ANOTHER_PHONE_WRITING_PREFIX: String = "backup_another_phone_writing_"
        const val NAME_SEPARATOR: Char = '|'
    }
}
