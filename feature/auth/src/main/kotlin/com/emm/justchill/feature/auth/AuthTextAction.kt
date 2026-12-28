package com.emm.justchill.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun AuthTextAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors: EmmColors = LocalEmmColors.current

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .clip(LocalEmmRadii.current.rS)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = LocalEmmSpacing.current.s12),
    ) {
        Text(
            text = label,
            style = LocalEmmType.current.bodyM,
            color = if (enabled) colors.textPrimary else colors.textSecondary,
        )
    }
}

@PreviewAtom
@Composable
private fun AuthTextActionPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            AuthTextAction(label = "¿No tienes cuenta? Créala", onClick = {})
            AuthTextAction(label = "Reenviando…", onClick = {}, enabled = false)
        }
    }
}
