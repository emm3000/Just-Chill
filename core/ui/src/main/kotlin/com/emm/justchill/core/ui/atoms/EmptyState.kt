package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun EmptyState(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    look: EmptyStateLook = EmptyStateLook.Page,
    action: (@Composable () -> Unit)? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current

    Column(
        verticalArrangement = if (look == EmptyStateLook.Page) Arrangement.Center else Arrangement.Top,
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    ) {
        if (look == EmptyStateLook.Page) BrandMark(color = colors.surface2)
        Column(modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s6)) {
            Text(
                text = title,
                style = type.headlineL.copy(lineBreak = LineBreak.Heading),
                color = colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = text,
                style = type.bodyL,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = spacing.s2, bottom = spacing.s4),
            )
            action?.invoke()
        }
    }
}

@PreviewAtom
@Composable
private fun EmptyStatePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            EmptyState(
                title = "Cuentas claras",
                text = "Nadie te debe y no debes nada. Si prestas o te prestan, anótalo aquí.",
                action = { NeutralButton(label = "Anotar una deuda", onClick = {}) },
            )
        }
    }
}
