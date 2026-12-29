package com.emm.justchill.feature.home.search.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.components.OutdatedPageNotice
import com.emm.justchill.feature.home.search.SearchPage

@Composable
internal fun NothingAskedMessage(modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    ScrollingMessage(modifier = modifier) {
        MessageTitle(
            text = "Busca en todos tus meses",
            modifier = Modifier.padding(horizontal = spacing.s5).semantics { heading() },
        )
        MessageHint(text = "Escribe una palabra o un monto, o elige una categoría.")
    }
}

@Composable
internal fun NothingFoundMessage(
    page: SearchPage.NothingFound,
    onRetry: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    ScrollingMessage(modifier = modifier) {
        if (page.failure != null) OutdatedPageNotice(failure = page.failure, onRetry = onRetry)
        TextAnnouncedWhenStable(
            spoken = page.title,
            modifier = Modifier.padding(horizontal = spacing.s5).semantics { heading() },
        ) {
            MessageTitle(text = page.title)
        }
        MessageHint(text = page.hint)
        if (page.clearLabel != null) {
            NeutralButton(
                label = page.clearLabel,
                onClick = onClearFilters,
                modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5).padding(top = spacing.s4),
            )
        }
    }
}

@Composable
private fun ScrollingMessage(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = spacing.s8, bottom = spacing.s6),
    ) {
        content()
    }
}

@Composable
private fun MessageTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = LocalEmmType.current.headlineL.copy(lineBreak = LineBreak.Heading),
        color = LocalEmmColors.current.textPrimary,
        modifier = modifier,
    )
}

@Composable
private fun MessageHint(text: String) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Text(
        text = text,
        style = LocalEmmType.current.bodyL,
        color = LocalEmmColors.current.textSecondary,
        modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s2),
    )
}
