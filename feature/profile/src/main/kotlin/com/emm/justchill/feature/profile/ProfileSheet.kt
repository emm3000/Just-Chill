package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun ProfileSheet(
    title: String,
    paragraphs: List<String>,
    onDismiss: () -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    EmmSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s2),
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.s5),
        ) {
            Text(
                text = title,
                style = LocalEmmType.current.headlineM,
                color = LocalEmmColors.current.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            paragraphs.forEach { paragraph: String ->
                Text(
                    text = paragraph,
                    style = LocalEmmType.current.bodyL,
                    color = LocalEmmColors.current.textSecondary,
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s2),
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5, vertical = spacing.s4),
            content = actions,
        )
    }
}
