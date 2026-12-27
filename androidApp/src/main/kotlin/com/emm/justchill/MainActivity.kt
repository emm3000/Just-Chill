package com.emm.justchill

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.emm.justchill.shell.AppNavHost
import com.emm.justchill.shell.EXTRA_ACCOUNT_ID
import com.emm.justchill.shell.EXTRA_CATEGORY_ID
import com.emm.justchill.shell.EXTRA_TYPE
import com.emm.justchill.shell.ShortcutIntent

class MainActivity : ComponentActivity() {

    private var shortcut by mutableStateOf(ShortcutIntent())
    private var shortcutRequestId by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        if (savedInstanceState == null) {
            shortcut = intent.toShortcutIntent()
            shortcutRequestId++
        }
        setContent {
            AppNavHost(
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

    private fun Intent?.toShortcutIntent(): ShortcutIntent = ShortcutIntent(
        action = this?.action,
        accountId = this?.getStringExtra(EXTRA_ACCOUNT_ID),
        categoryId = this?.getStringExtra(EXTRA_CATEGORY_ID),
        type = this?.getStringExtra(EXTRA_TYPE),
    )
}
