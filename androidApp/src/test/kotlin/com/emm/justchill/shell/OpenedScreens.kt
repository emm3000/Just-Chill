package com.emm.justchill.shell

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowApplication

internal fun takeOpenedScreens(): List<String?> {
    val application: ShadowApplication = shadowOf(ApplicationProvider.getApplicationContext<Application>())
    return generateSequence { application.nextStartedActivity }.map { intent: Intent -> intent.action }.toList()
}
