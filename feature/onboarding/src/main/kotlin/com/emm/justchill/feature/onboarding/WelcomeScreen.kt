package com.emm.justchill.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.atoms.BrandMark
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val WelcomeDot: Dp = 80.dp

private val SmallestDot: Dp = 24.dp

private val markInTheRoomLeft: MeasurePolicy = MarkInTheRoomLeftPolicy(smallestScale = SmallestDot / WelcomeDot)

private const val WELCOME_MARK_END: Float = 0.94f

@Composable
fun WelcomeScreen(
    isBringingCopy: Boolean,
    onFirstSpendClick: () -> Unit,
    onBringCopyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        WelcomePromise(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()))
        WaysIn(
            isBringingCopy = isBringingCopy,
            onFirstSpendClick = onFirstSpendClick,
            onBringCopyClick = onBringCopyClick,
        )
    }
}

@Composable
private fun WelcomePromise(modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current

    Layout(
        content = {
            Text(
                text = "JustChill",
                style = type.headlineM,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s4),
            )
            BrandMark(color = colors.accentInk, dotSize = WelcomeDot, endShareOfWidth = WELCOME_MARK_END)
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.s3),
                modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s4),
            ) {
                Text(
                    text = "Anota lo que gastas y relájate",
                    style = type.headlineHero.copy(lineBreak = LineBreak.Heading),
                    color = colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "Escribe cuánto fue, toca en qué, y listo.",
                    style = type.bodyL.copy(lineBreak = LineBreak.Heading),
                    color = colors.textSecondary,
                )
            }
        },
        measurePolicy = markInTheRoomLeft,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun WaysIn(isBringingCopy: Boolean, onFirstSpendClick: () -> Unit, onBringCopyClick: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = Modifier.fillMaxWidth().padding(start = spacing.s5, end = spacing.s5, bottom = spacing.s5)) {
        MainButton(
            label = "Anotar mi primer gasto",
            onClick = onFirstSpendClick,
            state = if (isBringingCopy) ButtonState.Disabled else ButtonState.Enabled,
        )
        QuietButton(
            label = if (isBringingCopy) "Trayendo tu copia…" else "Ya tengo una copia",
            onClick = onBringCopyClick,
            isEnabled = !isBringingCopy,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "Sin cuenta ni anuncios. Funciona sin internet.",
            style = LocalEmmType.current.bodyM.copy(lineBreak = LineBreak.Heading),
            color = LocalEmmColors.current.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = spacing.s1),
        )
    }
}

@Preview
@Composable
private fun WelcomeScreenPreview() {
    EmmTheme { WelcomeScreen(isBringingCopy = false, onFirstSpendClick = {}, onBringCopyClick = {}) }
}

@Preview
@Composable
private fun WelcomeScreenLightPreview() {
    EmmTheme(isDark = false) { WelcomeScreen(isBringingCopy = false, onFirstSpendClick = {}, onBringCopyClick = {}) }
}

@Preview(widthDp = 360, heightDp = 640, fontScale = 1.3f)
@Composable
private fun WelcomeScreenSmallPhonePreview() {
    EmmTheme { WelcomeScreen(isBringingCopy = true, onFirstSpendClick = {}, onBringCopyClick = {}) }
}
