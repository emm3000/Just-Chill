package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private const val CARET: String = "caret"

private const val LINE_BOX_EM: Float = 1.21f

private val CaretWidth: Dp = 4.dp

private val CaretHeight: TextUnit = 0.77.em

private val CaretRoom: TextUnit = 0.12.em

private val SmallestAmount: TextUnit = 12.sp

private val SizeStep: TextUnit = 1.sp

@Composable
fun TypedAmountLine(typed: TypedAmount, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val amountInk: Color = if (typed.money == Money.Zero) colors.textSecondary else colors.typedInk
    val inset: PaddingValues =
        if (colors.isTypedGroundPainted) PaddingValues(spacing.s4, spacing.s1) else PaddingValues()
    val tallestLine: Dp = with(LocalDensity.current) { LocalEmmType.current.amountTyped.fontSize.toDp() } * LINE_BOX_EM
    val toldAmount: String? = rememberFailureToldOncePerCount(typed.spoken, typed.refusedKeyCount)

    BoxWithConstraints(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .background(color = colors.typedGround, shape = LocalEmmRadii.current.rBlock)
            .padding(inset)
            .height(tallestLine)
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                if (toldAmount != null) contentDescription = toldAmount
            },
    ) {
        key(constraints.maxHeight) {
            CurrencyAndAmount(shownAmount = typed.shown, amountInk = amountInk)
        }
    }
}

@Composable
private fun CurrencyAndAmount(shownAmount: String, amountInk: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2)) {
        Currency(modifier = Modifier.alignByBaseline().semantics { hideFromAccessibility() })
        AmountWithCaret(
            text = shownAmount,
            ink = amountInk,
            modifier = Modifier
                .weight(1f)
                .alignByBaseline()
                .semantics { hideFromAccessibility() },
        )
    }
}

@Composable
private fun Currency(modifier: Modifier = Modifier) {
    val style: TextStyle = LocalEmmType.current.headlineL

    Text(
        text = "S/",
        style = style.copy(lineHeight = TextUnit.Unspecified),
        color = LocalEmmColors.current.typedCurrencyInk,
        maxLines = 1,
        softWrap = false,
        autoSize = shrinkingFrom(style.fontSize),
        modifier = modifier,
    )
}

private fun shrinkingFrom(largest: TextUnit): TextAutoSize =
    TextAutoSize.StepBased(minFontSize = SmallestAmount, maxFontSize = largest, stepSize = SizeStep)

@Composable
private fun AmountWithCaret(text: String, ink: Color, modifier: Modifier = Modifier) {
    val style: TextStyle = LocalEmmType.current.amountTyped
    val caretInk: Color = LocalEmmColors.current.typedInk
    val textWithCaret: AnnotatedString = buildAnnotatedString {
        append(text)
        appendInlineContent(CARET, " ")
    }

    Text(
        text = textWithCaret,
        style = style.copy(lineHeight = TextUnit.Unspecified),
        color = ink,
        maxLines = 1,
        softWrap = false,
        autoSize = shrinkingFrom(style.fontSize),
        inlineContent = mapOf(
            CARET to InlineTextContent(
                Placeholder(
                    width = CaretRoom,
                    height = CaretHeight,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                ),
            ) { Caret(ink = caretInk) },
        ),
        modifier = modifier,
    )
}

@Composable
private fun Caret(ink: Color) {
    Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.width(CaretWidth).fillMaxHeight().background(color = ink, shape = CircleShape))
    }
}

@PreviewAtom
@Composable
private fun TypedAmountLinePreview() {
    EmmTheme {
        val spacing: EmmSpacing = LocalEmmSpacing.current
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s4),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(spacing.s5),
        ) {
            listOf("", "18", "1250.5", "9999999.99").forEach { text: String ->
                TypedAmountLine(typed = TypedAmount(text))
            }
        }
    }
}
