package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    total: String? = null,
    totalTone: AmountTone = AmountTone.Mute,
    spokenTotal: String? = total,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { heading() }
            .padding(start = spacing.s5, top = spacing.s6, end = spacing.s5, bottom = spacing.s1),
    ) {
        Text(text = title, style = type.labelL, color = colors.textSecondary, modifier = Modifier.weight(1f))
        if (total != null) SectionTotal(text = total, spokenText = spokenTotal, ink = totalTone.color(colors))
    }
}

@Composable
private fun SectionTotal(text: String, spokenText: String?, ink: Color) {
    val hasOtherWords: Boolean = spokenText != null && spokenText != text

    Text(
        text = text,
        style = LocalEmmType.current.amountS,
        color = ink,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.semantics { if (hasOtherWords) contentDescription = spokenText },
    )
}

@PreviewAtom
@Composable
private fun SectionTitlePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            SectionTitle(title = "Hoy", total = "S/\u00A030.50")
            SectionTitle(title = "Te deben", total = "2 personas")
            SectionTitle(title = "Diciembre", total = "+S/\u00A03,200.00", totalTone = AmountTone.Pos)
            SectionTitle(title = "La app")
        }
    }
}
