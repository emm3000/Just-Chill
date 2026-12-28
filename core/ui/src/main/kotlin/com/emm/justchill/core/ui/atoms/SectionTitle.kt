package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, total: String? = null) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val ink: Color = LocalEmmColors.current.textSecondary

    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { heading() }
            .padding(start = spacing.s5, top = spacing.s6, end = spacing.s5, bottom = spacing.s1),
    ) {
        Text(text = title, style = type.labelL, color = ink, modifier = Modifier.padding(end = spacing.s3))
        if (total != null) Text(text = total, style = type.amountS, color = ink, maxLines = 1, softWrap = false)
    }
}

@PreviewAtom
@Composable
private fun SectionTitlePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            SectionTitle(title = "Hoy", total = "S/\u00A030.50")
            SectionTitle(title = "Te deben", total = "2 personas")
            SectionTitle(title = "La app")
        }
    }
}
