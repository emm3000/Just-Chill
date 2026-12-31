package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.text.style.TextOverflow
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private const val TEXT_MAX_LINES: Int = 2

@Composable
internal fun RowText(
    title: String,
    isTitleWhole: Boolean,
    titleDetail: String?,
    labelAbove: String?,
    secondLine: String?,
    isSecondLineWhole: Boolean,
) {
    Column {
        if (labelAbove != null) SupportingText(labelAbove)
        TitleBesideDetail(title = title, isTitleWhole = isTitleWhole, titleDetail = titleDetail)
        if (secondLine != null) {
            SupportingText(text = secondLine, maxLines = if (isSecondLineWhole) Int.MAX_VALUE else TEXT_MAX_LINES)
        }
    }
}

@Composable
private fun TitleBesideDetail(title: String, isTitleWhole: Boolean, titleDetail: String?) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current

    Row(horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s1)) {
        Text(
            text = title,
            style = type.titleM,
            color = colors.textPrimary,
            maxLines = if (isTitleWhole) Int.MAX_VALUE else TEXT_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).alignBy(LastBaseline),
        )
        if (titleDetail != null) {
            Text(
                text = titleDetail,
                style = type.bodyM,
                color = colors.textSecondary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.alignBy(FirstBaseline),
            )
        }
    }
}

@Composable
private fun SupportingText(text: String, maxLines: Int = TEXT_MAX_LINES) {
    Text(
        text = text,
        style = LocalEmmType.current.bodyM,
        color = LocalEmmColors.current.textSecondary,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}
