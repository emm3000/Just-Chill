package com.emm.justchill.feature.loan

import androidx.lifecycle.SavedStateHandle
import kotlinx.serialization.json.Json

private const val DRAFT: String = "draft"

private val draftJson: Json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

internal inline fun <reified T> SavedStateHandle.keepDraft(draft: T) {
    set(DRAFT, draftJson.encodeToString(draft))
}

internal inline fun <reified T> SavedStateHandle.readableDraftOrNull(): T? = try {
    get<String>(DRAFT)?.let { json: String -> draftJson.decodeFromString<T>(json) }
} catch (_: IllegalArgumentException) {
    null
}
