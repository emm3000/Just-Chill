package com.emm.drivetry

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ConnectionState { NEVER, CONNECTED, LOST }

class Connection(context: Context) {

    private val preferences: SharedPreferences = context.getSharedPreferences("connection", Context.MODE_PRIVATE)
    private val current: MutableStateFlow<ConnectionState> =
        MutableStateFlow(ConnectionState.valueOf(preferences.getString("state", null) ?: ConnectionState.NEVER.name))

    val state: StateFlow<ConnectionState> = current

    val installation: String = preferences.getString("installation", null)
        ?: UUID.randomUUID().toString().take(6).also { preferences.edit { putString("installation", it) } }

    val hoursSinceLastToken: Double?
        get() = preferences.getLong("lastTokenAt", 0)
            .takeIf { it > 0 }
            ?.let { (System.currentTimeMillis() - it) / MILLIS_PER_HOUR }

    fun gotToken() {
        preferences.edit { putLong("lastTokenAt", System.currentTimeMillis()) }
        move(ConnectionState.CONNECTED)
    }

    fun lost() = move(ConnectionState.LOST)

    private fun move(state: ConnectionState) {
        preferences.edit { putString("state", state.name) }
        current.value = state
    }

    private companion object {
        const val MILLIS_PER_HOUR: Double = 3_600_000.0
    }
}
