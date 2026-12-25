package com.emm.justchill.core

import android.util.Log
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.google.firebase.crashlytics.FirebaseCrashlytics

private const val TAG = "JustChill"

class CrashReportingDiagnosticsLogger : DiagnosticsLogger {

    @Suppress("TooGenericExceptionCaught")
    override fun warn(message: String, throwable: Throwable?) {
        Log.w(TAG, message, throwable)
        try {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.log(message)
            if (throwable != null) crashlytics.recordException(throwable)
        } catch (e: Exception) {
            Log.w(TAG, "Crashlytics unavailable; report kept local", e)
        }
    }
}
