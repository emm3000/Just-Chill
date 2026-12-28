package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun ExitButton(exit: HeaderExit, onClick: () -> Unit) {
    HeaderButton(
        icon = when (exit) {
            HeaderExit.Back -> Icons.AutoMirrored.Rounded.ArrowBack
            HeaderExit.Close -> Icons.Rounded.Close
        },
        contentDescription = when (exit) {
            HeaderExit.Back -> "Volver"
            HeaderExit.Close -> "Cerrar"
        },
        onClick = onClick,
        modifier = Modifier.padding(end = LocalEmmSpacing.current.s1),
    )
}

@PreviewAtom
@Composable
private fun ExitButtonPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            HeaderExit.entries.forEach { exit: HeaderExit -> ExitButton(exit = exit, onClick = {}) }
        }
    }
}
