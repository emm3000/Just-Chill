package com.emm.justchill.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun BringCopyScreen(
    isCloudBackupAvailable: Boolean,
    isBringing: Boolean,
    onBack: () -> Unit,
    onFromIdentityClick: () -> Unit,
    onFromFileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = "Traer una copia", exit = HeaderExit.Back(onBack))
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                text = "Tus movimientos vuelven tal como los dejaste.",
                style = LocalEmmType.current.bodyL,
                color = LocalEmmColors.current.textSecondary,
                modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s1, bottom = spacing.s2),
            )
            if (isCloudBackupAvailable) {
                SourceRow(
                    icon = Icons.Rounded.CloudDone,
                    title = "Desde tu cuenta",
                    secondLine = "Las copias que se guardan solas",
                    action = LabeledAction(label = "Ver tus copias", onClick = onFromIdentityClick)
                        .takeUnless { isBringing },
                )
            }
            SourceRow(
                icon = Icons.Rounded.Description,
                title = "Desde un archivo",
                secondLine = if (isBringing) "Trayendo tu copia…" else "El que guardaste antes",
                action = LabeledAction(label = "Elegir el archivo", onClick = onFromFileClick)
                    .takeUnless { isBringing },
            )
        }
    }
}

@Composable
private fun SourceRow(icon: ImageVector, title: String, secondLine: String, action: LabeledAction?) {
    ListRow(
        title = title,
        secondLine = secondLine,
        end = if (action == null) RowEnd.Bare else RowEnd.Chevron,
        lead = { IconPlate(icon = icon) },
        action = action,
    )
}

@Preview
@Composable
private fun BringCopyScreenPreview() {
    EmmTheme {
        BringCopyScreen(
            isCloudBackupAvailable = true,
            isBringing = false,
            onBack = {},
            onFromIdentityClick = {},
            onFromFileClick = {},
        )
    }
}

@Preview
@Composable
private fun BringCopyScreenLightPreview() {
    EmmTheme(isDark = false) {
        BringCopyScreen(
            isCloudBackupAvailable = false,
            isBringing = true,
            onBack = {},
            onFromIdentityClick = {},
            onFromFileClick = {},
        )
    }
}
