package com.emm.justchill.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.ui.atoms.OutlinedCta
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.atoms.StickyCTA
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun ManifestoScreen(isRevisit: Boolean, onStart: () -> Unit, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = spacing.s10, bottom = spacing.s4),
        ) {
            PageHeader(title = "Tu plata no necesita\nun dashboard.")
            ManifestoText(modifier = Modifier.padding(horizontal = spacing.s4, vertical = spacing.s6))
        }

        if (isRevisit) {
            OutlinedCta(
                label = "Volver",
                onClick = onStart,
                modifier = Modifier.padding(horizontal = spacing.s4, vertical = spacing.s4),
                leading = { RevisitArrow() },
            )
        } else {
            StickyCTA(label = "Empezar", onClick = onStart)
        }
    }
}

@Composable
private fun ManifestoText(modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s6)) {
        Text(
            text = "Necesita tu atención,\n30 segundos al día.",
            style = type.titleL,
            color = colors.textPrimary,
        )
        Text(
            text = "Sin cuenta obligatoria.\nSin notificaciones.\nSin que te vendamos nada.",
            style = type.bodyL,
            color = colors.textPrimary,
        )
        Text(
            text = "Solo tú, tu plata,\ny la verdad.",
            style = type.bodyL,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun RevisitArrow() {
    Icon(
        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
        contentDescription = null,
        tint = LocalEmmColors.current.textPrimary,
    )
}

@Preview
@Composable
private fun ManifestoScreenFirstLaunchPreview() {
    EmmTheme {
        ManifestoScreen(isRevisit = false, onStart = {})
    }
}

@Preview
@Composable
private fun ManifestoScreenSmallScreenPreview() {
    EmmTheme {
        ManifestoScreen(isRevisit = false, onStart = {})
    }
}

@Preview
@Composable
private fun ManifestoScreenRevisitPreview() {
    EmmTheme {
        ManifestoScreen(isRevisit = true, onStart = {})
    }
}
