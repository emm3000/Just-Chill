package com.emm.justchill.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun ControlOnGround(isDark: Boolean = true, control: @Composable () -> Unit) {
    EmmTheme(isDark = isDark) {
        Box(modifier = Modifier.fillMaxSize().background(LocalEmmColors.current.bg).padding(20.dp)) { control() }
    }
}
