package com.emm.justchill.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.BottomBarSpace
import com.emm.justchill.core.ui.preview.PreviewRedmi15CWidth
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmRadii
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.HomeRoute
import com.emm.justchill.feature.loan.LoansRoute
import com.emm.justchill.feature.report.ReportRoute

private const val ADD: String = "Anotar"
private const val ADD_SPOKEN: String = "Anotar movimiento"

private const val FADE_END: Float = 0.7f

private val AddKeyInset: Dp = 5.dp

private class BarPlace(
    val route: BottomBarRoute,
    val name: String,
    val icon: ImageVector,
    val iconWhenOpen: ImageVector,
)

private val PLACES: List<BarPlace> = listOf(
    BarPlace(HomeRoute, "Inicio", icon = Icons.Outlined.Home, iconWhenOpen = Icons.Rounded.Home),
    BarPlace(ReportRoute, "Resumen", icon = Icons.Outlined.BarChart, iconWhenOpen = Icons.Rounded.BarChart),
    BarPlace(LoansRoute, "Deudas", icon = Icons.Outlined.Handshake, iconWhenOpen = Icons.Rounded.Handshake),
)

internal val TAB_ROUTES: List<BottomBarRoute> = PLACES.map(BarPlace::route)

@Composable
fun AppBottomBar(
    current: BottomBarRoute,
    onSelectTab: (BottomBarRoute) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ground: Color = LocalEmmColors.current.bg
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .height(BottomBarSpace + spacing.s6)
            .background(Brush.verticalGradient(0f to ground.copy(alpha = 0f), FADE_END to ground)),
    ) {
        FloatingBar(
            current = current,
            onSelectTab = onSelectTab,
            onAdd = onAdd,
            modifier = Modifier
                .padding(start = spacing.s3, end = spacing.s3, bottom = spacing.s2)
                .height(BottomBarSpace - spacing.s2),
        )
    }
}

@Composable
private fun FloatingBar(
    current: BottomBarRoute,
    onSelectTab: (BottomBarRoute) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val radii: EmmRadii = LocalEmmRadii.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(radii.rFull)
            .background(colors.surface1)
            .border(spacing.hairline, colors.border, radii.rFull)
            .pointerInput(Unit) {}
            .semantics { isTraversalGroup = true }
            .padding(start = spacing.s2, end = spacing.hairline + AddKeyInset),
    ) {
        val fit: BarFit = rememberBarFit(width = constraints.maxWidth)

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f).fillMaxHeight().selectableGroup()) {
                PLACES.forEachIndexed { index: Int, place: BarPlace ->
                    PlaceKey(
                        place = place,
                        isOpen = place.route == current,
                        nameStyle = fit.nameStyle,
                        onClick = { onSelectTab(place.route) },
                        modifier = Modifier.weight(fit.placeWidths[index].toFloat()).fillMaxHeight(),
                    )
                }
            }
            AddKey(labelStyle = fit.actionStyle, hasIcon = fit.hasActionIcon, onClick = onAdd)
        }
    }
}

@Composable
private fun rememberBarFit(width: Int): BarFit {
    val measurer: TextMeasurer = rememberTextMeasurer()
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val spaces: BarSpaces = with(LocalDensity.current) {
        BarSpaces(
            besideName = spacing.s1.roundToPx(),
            narrowestPlace = spacing.s12.roundToPx(),
            besideAction = spacing.s4.roundToPx(),
            actionIconAndGap = (spacing.s5 + spacing.s2).roundToPx(),
        )
    }

    return remember(measurer, type, spaces, width) {
        BarFitter(measurer, nameStyle = type.caption, actionStyle = type.titleM, spaces = spaces)
            .fit(names = PLACES.map(BarPlace::name), action = ADD, width = width)
    }
}

@Composable
private fun PlaceKey(
    place: BarPlace,
    isOpen: Boolean,
    nameStyle: TextStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val tint: Color = if (isOpen) colors.textPrimary else colors.textSecondary
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(LocalEmmRadii.current.rBlock)
            .selectable(
                selected = isOpen,
                interactionSource = interactionSource,
                indication = ripple(color = colors.textPrimary),
                role = Role.Tab,
                onClick = onClick,
            ),
    ) {
        Icon(
            imageVector = if (isOpen) place.iconWhenOpen else place.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(spacing.s6),
        )
        Text(
            text = place.name,
            style = nameStyle,
            color = tint,
            softWrap = false,
            modifier = Modifier.padding(top = spacing.s1),
        )
    }
}

@Composable
private fun AddKey(labelStyle: TextStyle, hasIcon: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        modifier = modifier
            .padding(vertical = spacing.hairline + AddKeyInset)
            .fillMaxHeight()
            .clip(LocalEmmRadii.current.rFull)
            .background(colors.accent)
            .semantics { contentDescription = ADD_SPOKEN }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.onAccent),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = spacing.s4),
    ) {
        if (hasIcon) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = colors.onAccent,
                modifier = Modifier.size(spacing.s5),
            )
        }
        Text(
            text = ADD,
            style = labelStyle,
            color = colors.onAccent,
            softWrap = false,
        )
    }
}

@Preview
@PreviewRedmi15CWidth
@Composable
private fun AppBottomBarPreview() {
    EmmTheme { AppBottomBar(current = HomeRoute, onSelectTab = {}, onAdd = {}) }
}

@Preview
@PreviewRedmi15CWidth
@Composable
private fun AppBottomBarLightPreview() {
    EmmTheme(isDark = false) { AppBottomBar(current = LoansRoute, onSelectTab = {}, onAdd = {}) }
}
