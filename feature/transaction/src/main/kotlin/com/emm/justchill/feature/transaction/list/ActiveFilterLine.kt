package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun ActiveFilterLine(
    segments: List<FilterBannerSegment>,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = spacing.s6, end = spacing.s3),
        ) {
            Text(
                text = segments.toAnnotatedString(),
                style = LocalEmmType.current.bodyM,
                color = LocalEmmColors.current.textPrimary,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = spacing.s2),
            )
            ClearFilterButton(onClear = onClear)
        }
        Hairline(insetStart = spacing.s6, insetEnd = spacing.s6)
    }
}

private fun List<FilterBannerSegment>.toAnnotatedString(): AnnotatedString = buildAnnotatedString {
    forEach { segment: FilterBannerSegment ->
        when (segment.kind) {
            FilterBannerSegmentKind.Plain, FilterBannerSegmentKind.Query -> append(segment.text)

            FilterBannerSegmentKind.Emphasis ->
                withStyle(SpanStyle(fontWeight = FontWeight.W600)) { append(segment.text) }
        }
    }
}

@Composable
private fun ClearFilterButton(onClear: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = Modifier
            .heightIn(min = spacing.s12)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClear,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(LocalEmmRadii.current.rS)
                .indication(interactionSource, ripple())
                .padding(horizontal = spacing.s3, vertical = spacing.s2),
        ) {
            Text(text = "Limpiar", style = type.labelL, color = colors.textSecondary)
            Spacer(Modifier.width(spacing.s1))
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Limpiar filtro",
                tint = colors.textSecondary,
                modifier = Modifier.size(spacing.s4),
            )
        }
    }
}
