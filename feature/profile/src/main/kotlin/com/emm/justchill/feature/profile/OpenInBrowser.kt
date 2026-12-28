package com.emm.justchill.feature.profile

import androidx.compose.ui.platform.UriHandler
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.feature.profile.privacy.tryOpen

internal const val STORE_PAGE_URL: String = "https://play.google.com/store/apps/details?id=com.emm.justchill"

private const val NO_BROWSER: String = "No encontramos un navegador en tu teléfono."

internal fun NavHostBindings.openInBrowser(url: String, uriHandler: UriHandler) {
    if (!uriHandler.tryOpen(url)) showMessage(NO_BROWSER, EmmSnackbarTone.Error)
}
