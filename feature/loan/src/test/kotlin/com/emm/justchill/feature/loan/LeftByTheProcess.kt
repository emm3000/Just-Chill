package com.emm.justchill.feature.loan

import androidx.lifecycle.SavedStateHandle

internal fun SavedStateHandle.leftByTheProcess(): SavedStateHandle =
    SavedStateHandle(keys().associateWith { key: String -> get<Any?>(key) })
