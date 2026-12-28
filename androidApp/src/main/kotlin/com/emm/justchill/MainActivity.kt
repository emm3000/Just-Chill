package com.emm.justchill

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.preferences.ThemePreference
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.shell.AppNavHost
import com.emm.justchill.shell.EXTRA_ACCOUNT_ID
import com.emm.justchill.shell.EXTRA_CATEGORY_ID
import com.emm.justchill.shell.EXTRA_TYPE
import com.emm.justchill.shell.ShortcutIntent
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val themePreference: ThemePreference by inject()
    private var shortcut by mutableStateOf(ShortcutIntent())
    private var shortcutRequestId by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDarkAtStart: Boolean = themePreference.choice.value.isDark(isPhoneDark = resources.configuration.isDark())
        setTheme(windowTheme(isDarkAtStart))
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        paintWindow(isDarkAtStart)
        if (savedInstanceState == null) {
            shortcut = intent.toShortcutIntent()
            shortcutRequestId++
        }
        setContent {
            val choice: ThemeChoice by themePreference.choice.collectAsStateWithLifecycle()
            val isDark: Boolean = choice.isDark(isPhoneDark = isSystemInDarkTheme())
            LaunchedEffect(isDark) { paintWindow(isDark) }
            LaunchedEffect(choice) { showNextSplashIn(choice) }
            AppNavHost(
                isDark = isDark,
                shortcut = shortcut,
                shortcutRequestId = shortcutRequestId,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        shortcut = intent.toShortcutIntent()
        shortcutRequestId++
    }

    private fun Configuration.isDark(): Boolean =
        (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun Intent?.toShortcutIntent(): ShortcutIntent = ShortcutIntent(
        action = this?.action,
        accountId = this?.getStringExtra(EXTRA_ACCOUNT_ID),
        categoryId = this?.getStringExtra(EXTRA_CATEGORY_ID),
        type = this?.getStringExtra(EXTRA_TYPE),
    )
}
