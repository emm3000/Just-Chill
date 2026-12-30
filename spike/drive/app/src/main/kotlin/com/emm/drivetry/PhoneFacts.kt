package com.emm.drivetry

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build

fun phoneCode(): String = Build.MODEL.filter { it.isLetterOrDigit() && it.code < 128 }

fun currentNetwork(context: Context): NetworkKind {
    val manager: ConnectivityManager = context.getSystemService(ConnectivityManager::class.java)
    val capabilities: NetworkCapabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return NetworkKind.NONE
    return when {
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.WIFI
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkKind.MOBILE
        else -> NetworkKind.OTHER
    }
}

fun watchBlockedNetwork(context: Context, onBlocked: () -> Unit) {
    context.getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(
        object : ConnectivityManager.NetworkCallback() {
            override fun onBlockedStatusChanged(network: Network, blocked: Boolean) {
                if (blocked) onBlocked()
            }
        },
    )
}

fun deathOf(context: Context, attempt: Try): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return "este Android no dice por qué"
    val exit: ApplicationExitInfo = context.getSystemService(ActivityManager::class.java)
        .getHistoricalProcessExitReasons(context.packageName, attempt.pid, 0)
        .find { it.timestamp >= attempt.startedAt }
        ?: return "Android no guardó por qué"
    val afterStart: Long = (exit.timestamp - attempt.startedAt) / 1_000
    return "${reasonOf(exit.reason)}, $afterStart s después de salir. ${exit.description.orEmpty()}".trim()
}

private fun reasonOf(reason: Int): String = when (reason) {
    ApplicationExitInfo.REASON_USER_REQUESTED -> "la cerraste desde recientes o con «Forzar detención»"
    ApplicationExitInfo.REASON_LOW_MEMORY -> "Android la cerró por falta de memoria"
    ApplicationExitInfo.REASON_SIGNALED -> "Android la mató con una señal"
    ApplicationExitInfo.REASON_FREEZER -> "Android la cerró mientras estaba congelada"
    ApplicationExitInfo.REASON_CRASH -> "la app falló"
    ApplicationExitInfo.REASON_ANR -> "la app no respondía"
    ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "se instaló otra versión"
    else -> "Android la cerró por el motivo $reason"
}
