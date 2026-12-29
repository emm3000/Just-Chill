package com.emm.justchill.core.crash

import android.util.Log
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.google.firebase.crashlytics.FirebaseCrashlytics
import java.util.Collections
import java.util.WeakHashMap

private const val TAG: String = "JustChill"

class CrashReportingDiagnosticsLogger : DiagnosticsLogger {

    private val recordedRoots: MutableSet<Throwable> =
        Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

    @Suppress("TooGenericExceptionCaught")
    override fun warn(message: String, throwable: Throwable?) {
        Log.w(TAG, message, throwable)
        try {
            val crashlytics: FirebaseCrashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.log(message)
            if (throwable != null && isNew(throwable)) crashlytics.recordException(throwable.withoutMessages())
        } catch (e: Exception) {
            Log.w(TAG, "Crashlytics unavailable; report kept local", e)
        }
    }

    private fun isNew(failure: Throwable): Boolean = recordedRoots.add(failure.chainOfCauses().last())
}
