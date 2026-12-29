package com.emm.justchill.core.ui

import androidx.activity.ComponentDialog
import org.robolectric.shadows.ShadowDialog

internal fun pressBackOnTheSheet() {
    checkNotNull(ShadowDialog.getLatestDialog() as? ComponentDialog).onBackPressedDispatcher.onBackPressed()
}
