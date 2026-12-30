package com.emm.drivetry

import android.content.Context

const val DRIVE_ADDRESS: String = "https://www.googleapis.com"

fun accessOf(context: Context): Access = GoogleAccess(context)
