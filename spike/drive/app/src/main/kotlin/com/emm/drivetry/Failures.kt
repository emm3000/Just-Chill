package com.emm.drivetry

import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes

private val EMAIL: Regex = Regex("[\\w.+-]+@[\\w-]+\\.[\\w.]+")

fun describe(failure: Exception): String {
    val text: String = when (failure) {
        is DriveRefusal -> "Drive ${failure.status} ${failure.reason}: ${failure.message}"
        is ApiException ->
            "Google ${failure.statusCode} ${CommonStatusCodes.getStatusCodeString(failure.statusCode)}: ${failure.message}"
        is AccessLost -> failure.message.orEmpty()
        else -> "${failure.javaClass.simpleName}: ${failure.message}"
    }
    return text.replace(EMAIL, "[correo]")
}
