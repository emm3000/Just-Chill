package com.emm.justchill.feature.loan

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.atoms.rememberFailureToldOncePerCount
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun padLineHeight(): Dp = with(LocalDensity.current) { LocalEmmType.current.titleM.lineHeight.toDp() }

@Composable
internal fun PadLine(
    text: String?,
    ink: Color,
    isAnnounced: Boolean,
    modifier: Modifier = Modifier,
    announcementCount: Int = 0,
) {
    val toldText: String? = rememberFailureToldOncePerCount(text, announcementCount)
    val style: TextStyle = LocalEmmType.current.titleM

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(padLineHeight())
            .semantics(mergeDescendants = true) {
                if (isAnnounced) liveRegion = LiveRegionMode.Polite
                if (toldText != null) contentDescription = toldText
            },
    ) {
        if (text != null) {
            Text(
                text = text,
                style = style,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize / 2, maxFontSize = style.fontSize),
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        }
    }
}

@PreviewAtom
@Composable
private fun PadLinePreview() {
    EmmTheme {
        PadLine(text = "Le faltarían S/\u00A0145.00", ink = LocalEmmColors.current.textPrimary, isAnnounced = false)
    }
}
