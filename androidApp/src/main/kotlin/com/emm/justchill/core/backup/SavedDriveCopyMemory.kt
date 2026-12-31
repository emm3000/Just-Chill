package com.emm.justchill.core.backup

import android.content.SharedPreferences
import androidx.core.content.edit
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import kotlin.time.Instant

private const val KEY_PHONE_CODE: String = "phone_code"
private const val KEY_IS_ON: String = "is_on"
private const val KEY_LEDGER_READ_AT: String = "ledger_read_at"
private const val KEY_LAST_FAILURE: String = "last_failure"

class SavedDriveCopyMemory(private val preferences: SharedPreferences, private val ids: UniqueIdProvider) :
    DriveCopyMemory {

    override val phoneCode: String by lazy { preferences.getString(KEY_PHONE_CODE, null) ?: newPhoneCode() }

    override val isOn: Boolean
        get() = preferences.getBoolean(KEY_IS_ON, false)

    override val ledgerReadAt: Instant?
        get() {
            if (KEY_LEDGER_READ_AT !in preferences) return null
            return Instant.fromEpochMilliseconds(preferences.getLong(KEY_LEDGER_READ_AT, 0))
        }

    override val lastFailure: DriveCopyFailure?
        get() {
            val name: String? = preferences.getString(KEY_LAST_FAILURE, null)
            return DriveCopyFailure.entries.find { failure: DriveCopyFailure -> failure.name == name }
        }

    override fun turnOn(): Unit = preferences.edit(commit = true) {
        putBoolean(KEY_IS_ON, true)
        remove(KEY_LAST_FAILURE)
    }

    override fun turnOff(): Unit = preferences.edit(commit = true) { putBoolean(KEY_IS_ON, false) }

    override fun recordCopy(ledgerReadAt: Instant): Unit = preferences.edit(commit = true) {
        putLong(KEY_LEDGER_READ_AT, ledgerReadAt.toEpochMilliseconds())
        remove(KEY_LAST_FAILURE)
    }

    override fun recordFailure(failure: DriveCopyFailure): Unit = preferences.edit(commit = true) {
        putString(KEY_LAST_FAILURE, failure.name)
    }

    override fun forgetLastCopy(): Unit = preferences.edit(commit = true) { remove(KEY_LEDGER_READ_AT) }

    private fun newPhoneCode(): String {
        val code: String = ids.id
        preferences.edit(commit = true) { putString(KEY_PHONE_CODE, code) }
        return code
    }
}
