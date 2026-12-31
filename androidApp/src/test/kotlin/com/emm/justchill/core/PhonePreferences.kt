package com.emm.justchill.core

import android.content.Context
import android.content.SharedPreferences
import org.robolectric.RuntimeEnvironment

fun phonePreferences(): SharedPreferences =
    RuntimeEnvironment.getApplication().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

fun phoneDriveCopyPreferences(): SharedPreferences =
    RuntimeEnvironment.getApplication().getSharedPreferences("justchill_cloud_copy", Context.MODE_PRIVATE)
