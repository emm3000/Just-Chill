package com.emm.justchill.feature.profile.drive

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun DriveCopiesSection(
    search: DriveSearch,
    isSearching: Boolean,
    copyOnItsWay: DriveCopy?,
    canChoose: Boolean,
    onChoose: (DriveCopy) -> Unit,
    onRetry: () -> Unit,
) {
    when (search) {
        DriveSearch.NotDone -> Unit

        is DriveSearch.Failed ->
            SearchFailed(reason = googleFailureText(search.failure), isRetrying = isSearching, onRetry = onRetry)

        is DriveSearch.Done -> if (search.copies.isEmpty()) {
            NoCopies()
        } else {
            FoundCopies(search.copies, copyOnItsWay = copyOnItsWay, canChoose = canChoose, onChoose = onChoose)
        }
    }
}

@Composable
private fun SearchFailed(reason: String, isRetrying: Boolean, onRetry: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    Column(modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s4)) {
        FailureLine(message = reason, failureCount = 0)
        NeutralButton(
            label = "Reintentar",
            onClick = onRetry,
            state = if (isRetrying) ButtonState.Busy else ButtonState.Enabled,
            modifier = Modifier.padding(top = spacing.s4),
        )
    }
}

@Composable
private fun NoCopies() {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.s5, vertical = spacing.s4)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(text = NO_COPIES, style = LocalEmmType.current.titleM, color = LocalEmmColors.current.textPrimary)
        Text(
            text = "Si guardaste una en un archivo, tráela desde ahí.",
            style = LocalEmmType.current.bodyL,
            color = LocalEmmColors.current.textSecondary,
            modifier = Modifier.padding(top = spacing.s1),
        )
    }
}

@Composable
private fun FoundCopies(
    copies: List<ListedDriveCopy>,
    copyOnItsWay: DriveCopy?,
    canChoose: Boolean,
    onChoose: (DriveCopy) -> Unit,
) {
    SectionTitle(title = "Tus copias en Google Drive")
    copies.forEach { listed: ListedDriveCopy ->
        ListRow(
            title = listed.moment,
            secondLine = if (listed.copy == copyOnItsWay) "Trayendo tu copia…" else listed.phoneText(),
            end = RowEnd.Bare,
            lead = { IconPlate(icon = Icons.Rounded.Smartphone) },
            action = LabeledAction(label = "Traer esta copia") { onChoose(listed.copy) }.takeIf { canChoose },
        )
    }
}

private fun ListedDriveCopy.phoneText(): String =
    if (isFromThisPhone) "De este teléfono" else "De otro teléfono, o de antes de reinstalar"

@PreviewAtom
@Composable
private fun DriveCopiesSectionPreview() {
    val copies: List<ListedDriveCopy> = listOf(
        ListedDriveCopy(DriveCopy(id = "1", name = ""), "30 dic, 21:40", isFromThisPhone = true),
        ListedDriveCopy(DriveCopy(id = "2", name = ""), "29 dic, 8:05", isFromThisPhone = false),
    )
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            DriveCopiesSection(
                search = DriveSearch.Done(copies),
                isSearching = false,
                copyOnItsWay = copies.last().copy,
                canChoose = false,
                onChoose = {},
                onRetry = {},
            )
        }
    }
}
