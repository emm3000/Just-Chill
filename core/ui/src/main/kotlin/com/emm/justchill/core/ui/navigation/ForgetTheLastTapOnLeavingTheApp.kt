package com.emm.justchill.core.ui.navigation

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

@Composable
fun ForgetTheLastTapOnLeavingTheApp() {
    val page: View = LocalView.current

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { page.lastLiftOnAPage = null }
}
