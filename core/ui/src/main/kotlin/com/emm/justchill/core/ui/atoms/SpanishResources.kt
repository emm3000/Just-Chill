package com.emm.justchill.core.ui.atoms

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Composable
internal fun rememberSpanishResources(): Resources {
    val context: Context = LocalContext.current
    val phone: Configuration = LocalConfiguration.current

    return remember(context, phone) {
        val spanish = Configuration(phone)
        spanish.setLocale(Locale.forLanguageTag("es"))
        context.createConfigurationContext(spanish).resources
    }
}
