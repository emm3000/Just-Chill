package com.emm.drivetry

import android.content.Context
import android.content.Intent

const val DRIVE_ADDRESS: String = "http://10.0.2.2:8209"

fun accessOf(@Suppress("UNUSED_PARAMETER") context: Context): Access = InventedAccess()

private class InventedAccess : Access {

    private var takenAway: Boolean = false

    override fun missingServices(): String? = null

    override suspend fun ask(): TokenAnswer {
        if (!takenAway) return TokenAnswer.Granted("invented")
        takenAway = false
        return TokenAnswer.NeedsScreen(screen = null)
    }

    override suspend fun forget(token: String) {
        takenAway = true
    }

    override fun tokenFrom(screenResult: Intent?): String = "invented"
}
