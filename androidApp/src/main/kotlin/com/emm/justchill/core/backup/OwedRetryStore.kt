package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.LedgerReplacementListener
import com.russhwolf.settings.Settings
import kotlin.time.Instant

internal class OwedRetryStore(private val settings: Settings) : LedgerReplacementListener {

    fun notBefore(userId: String): Instant? =
        settings.getLongOrNull("$KEY_RETRY_NOT_BEFORE_PREFIX$userId")?.let(Instant::fromEpochMilliseconds)

    fun owe(userId: String, notBefore: Instant) {
        settings.putLong("$KEY_RETRY_NOT_BEFORE_PREFIX$userId", notBefore.toEpochMilliseconds())
    }

    fun clear(userId: String) {
        settings.remove("$KEY_RETRY_NOT_BEFORE_PREFIX$userId")
    }

    override fun onLedgerReplaced() {
        settings.keys.filter { key: String -> key.startsWith(KEY_RETRY_NOT_BEFORE_PREFIX) }.forEach(settings::remove)
    }

    private companion object {
        const val KEY_RETRY_NOT_BEFORE_PREFIX: String = "backup_retry_not_before_"
    }
}
