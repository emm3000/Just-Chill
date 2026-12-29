package com.emm.justchill.feature.profile.choose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.profile.phrase.FORK_RULE

@Composable
internal fun CopyList(
    state: ChooseCopyUiState,
    newestFirst: List<CloudSnapshot>,
    onChoose: (CloudSnapshot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier) {
        if (state.isAfterSignIn) {
            CopiesFoundAfterSignIn()
        } else {
            SecondaryText(whoseCopies(state.session))
        }
        newestFirst.toSections(state.today).forEach { section: CopySection ->
            SectionTitle(title = section.title)
            section.copies.forEach { copy: CloudSnapshot -> CopyRow(copy = copy, state = state, onChoose = onChoose) }
        }
        SecondaryText(FORK_RULE, modifier = Modifier.padding(vertical = spacing.s4))
    }
}

@Composable
internal fun KeepThePhone(isEnabled: Boolean, onKeep: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5).padding(bottom = spacing.s4)) {
        QuietButton(
            label = KEEP_THE_PHONE,
            onClick = onKeep,
            isEnabled = isEnabled,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = COST_OF_KEEPING_THE_PHONE,
            style = LocalEmmType.current.bodyM,
            color = LocalEmmColors.current.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CopiesFoundAfterSignIn() {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column {
        Text(
            text = "Tu cuenta ya tiene copias",
            style = LocalEmmType.current.headlineL.copy(lineBreak = LineBreak.Heading),
            color = LocalEmmColors.current.textPrimary,
            modifier = Modifier.padding(horizontal = spacing.s5).semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
        )
        SecondaryText("¿Traes una a este teléfono?", modifier = Modifier.padding(top = spacing.s2))
    }
}

@Composable
private fun CopyRow(copy: CloudSnapshot, state: ChooseCopyUiState, onChoose: (CloudSnapshot) -> Unit) {
    val isOnItsWay: Boolean = copy == state.copyOnItsWay

    ListRow(
        title = copy.dayTitle(state.today),
        secondLine = if (isOnItsWay) "Trayendo esta copia…" else copy.takenAtLocalTime.hourText(),
        end = if (state.canChoose) RowEnd.Chevron else RowEnd.Bare,
        lead = { IconPlate(icon = Icons.Rounded.History) },
        action = LabeledAction(label = "Traer esta copia", onClick = { onChoose(copy) }).takeIf { state.canChoose },
        modifier = if (isOnItsWay) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier,
    )
}

@Composable
private fun SecondaryText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = LocalEmmType.current.bodyL,
        color = LocalEmmColors.current.textSecondary,
        modifier = modifier.padding(horizontal = LocalEmmSpacing.current.s5),
    )
}
