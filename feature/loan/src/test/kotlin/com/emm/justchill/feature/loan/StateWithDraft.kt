package com.emm.justchill.feature.loan

import androidx.lifecycle.SavedStateHandle

internal fun stateWithDraft(json: String): SavedStateHandle = SavedStateHandle(mapOf("draft" to json))
