package com.emm.justchill.feature.profile.privacy

import androidx.compose.ui.platform.UriHandler

internal const val FULL_POLICY_URL: String = "https://emm3000.github.io/Just-Chill/play/"

internal fun UriHandler.tryOpen(url: String): Boolean = try {
    openUri(url)
    true
} catch (_: IllegalArgumentException) {
    false
}
