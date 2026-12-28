package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.KeypadKey.DeleteAll
import com.emm.justchill.core.presentation.amount.KeypadKey.DeleteLast
import com.emm.justchill.core.presentation.amount.KeypadKey.Digit
import com.emm.justchill.core.presentation.amount.KeypadKey.Point
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val TallestKey: Dp = 56.dp

private val ShortestKey: Dp = 48.dp

private val DigitRows: List<List<Int>> = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))

val ShortestKeypadHeight: Dp = ShortestKey * (DigitRows.size + 1)

@Composable
fun Keypad(
    onKey: (KeypadKey) -> Unit,
    modifier: Modifier = Modifier,
    hasPoint: Boolean = true,
    isEnabled: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        DigitRows.forEach { digits: List<Int> ->
            Row(modifier = Modifier.weight(1f, fill = false).height(TallestKey)) {
                digits.forEach { digit: Int -> DigitKey(digit = digit, onKey = onKey, isEnabled = isEnabled) }
            }
        }
        Row(modifier = Modifier.weight(1f, fill = false).height(TallestKey)) {
            if (hasPoint) PointKey(onKey = onKey, isEnabled = isEnabled) else Spacer(modifier = Modifier.weight(1f))
            DigitKey(digit = 0, onKey = onKey, isEnabled = isEnabled)
            DeleteKey(onKey = onKey, isEnabled = isEnabled)
        }
    }
}

@Composable
private fun RowScope.DigitKey(digit: Int, onKey: (KeypadKey) -> Unit, isEnabled: Boolean) {
    Key(spokenName = "$digit", onPress = { onKey(Digit(digit)) }, isEnabled = isEnabled) { ink: Color ->
        KeyGlyph(text = "$digit", ink = ink)
    }
}

@Composable
private fun RowScope.PointKey(onKey: (KeypadKey) -> Unit, isEnabled: Boolean) {
    Key(spokenName = "Punto decimal", onPress = { onKey(Point) }, isEnabled = isEnabled) { ink: Color ->
        KeyGlyph(text = ".", ink = ink)
    }
}

@Composable
private fun RowScope.DeleteKey(onKey: (KeypadKey) -> Unit, isEnabled: Boolean) {
    Key(
        spokenName = "Borrar",
        onPress = { onKey(DeleteLast) },
        isEnabled = isEnabled,
        onLongPress = { onKey(DeleteAll) },
        spokenLongPress = "Borrar todo",
    ) { ink: Color ->
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(LocalEmmSpacing.current.s6),
        )
    }
}

@Composable
private fun RowScope.Key(
    spokenName: String,
    onPress: () -> Unit,
    isEnabled: Boolean,
    onLongPress: (() -> Unit)? = null,
    spokenLongPress: String? = null,
    glyph: @Composable (ink: Color) -> Unit,
) {
    val colors: EmmColors = LocalEmmColors.current
    val corner: Dp = LocalEmmSpacing.current.s5
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .pillFocusRing(isFocused = isFocused, color = colors.accentInk, corner = corner)
            .clip(RoundedCornerShape(corner))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.textPrimary),
                enabled = isEnabled,
                role = Role.Button,
                onLongClickLabel = spokenLongPress,
                onLongClick = onLongPress,
                onClick = onPress,
            )
            .semantics { contentDescription = spokenName },
    ) {
        glyph(if (isEnabled) colors.textPrimary else colors.textSecondary)
    }
}

@Composable
private fun KeyGlyph(text: String, ink: Color) {
    Text(
        text = text,
        style = LocalEmmType.current.headlineL,
        color = ink,
        modifier = Modifier.wrapContentHeight(unbounded = true),
    )
}

@PreviewAtom
@Composable
private fun KeypadPreview() {
    EmmTheme {
        val spacing: EmmSpacing = LocalEmmSpacing.current
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s6),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(spacing.s5),
        ) {
            Keypad(onKey = {})
            Keypad(onKey = {}, hasPoint = false, isEnabled = false)
        }
    }
}
