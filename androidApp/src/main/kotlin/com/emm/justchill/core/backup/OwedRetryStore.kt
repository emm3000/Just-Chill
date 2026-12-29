package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.LedgerReplacementListener
import com.russhwolf.settings.Settings
import kotlin.time.Instant

internal class OwedRetryStore(private val settings: Settings) : LedgerReplacementListener {

    fun retry(userId: String): OwedRetry? {
        val stored: String = settings.getStringOrNull("$KEY_OWED_RETRY_PREFIX$userId") ?: return null
        val [notBefore: String, refusals: String] = stored.split(FIELD_SEPARATOR)
        return OwedRetry(Instant.fromEpochMilliseconds(notBefore.toLong()), refusals.toInt())
    }

    fun owe(userId: String, retry: OwedRetry) {
        settings.putString(
            "$KEY_OWED_RETRY_PREFIX$userId",
            "${retry.notBefore.toEpochMilliseconds()}$FIELD_SEPARATOR${retry.refusals}",
        )
    }

    fun clear(userId: String) {
        settings.remove("$KEY_OWED_RETRY_PREFIX$userId")
    }

    override fun onLedgerReplaced() {
        settings.keys.filter { key: String -> key.startsWith(KEY_OWED_RETRY_PREFIX) }.forEach(settings::remove)
    }

    private companion object {
        const val KEY_OWED_RETRY_PREFIX: String = "backup_owed_retry_"
        const val FIELD_SEPARATOR: Char = '|'
    }
}
