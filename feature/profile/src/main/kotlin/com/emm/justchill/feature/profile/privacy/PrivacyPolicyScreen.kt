package com.emm.justchill.feature.profile.privacy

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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun PrivacyPolicyScreen(
    isCloudBackupAvailable: Boolean,
    onBack: () -> Unit,
    onFullPolicyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg),
    ) {
        ScreenHeader(title = "Privacidad", exit = HeaderExit.Back(onBack))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.s5, vertical = spacing.s4),
            verticalArrangement = Arrangement.spacedBy(spacing.s6),
        ) {
            privacyNotes(isCloudBackupAvailable).forEach { note: PrivacyNote -> NoteText(note) }
        }
        QuietButton(
            label = "Leer la política completa",
            onClick = onFullPolicyClick,
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5, vertical = spacing.s2),
        )
    }
}

@Composable
private fun NoteText(note: PrivacyNote) {
    Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s1)) {
        Text(
            text = note.title,
            style = LocalEmmType.current.titleL,
            color = LocalEmmColors.current.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(text = note.text, style = LocalEmmType.current.bodyL, color = LocalEmmColors.current.textSecondary)
    }
}

@Preview
@Composable
private fun PrivacyPolicyScreenPreview() {
    EmmTheme {
        PrivacyPolicyScreen(isCloudBackupAvailable = false, onBack = {}, onFullPolicyClick = {})
    }
}

@Preview
@Composable
private fun PrivacyPolicyScreenLightPreview() {
    EmmTheme(isDark = false) {
        PrivacyPolicyScreen(isCloudBackupAvailable = true, onBack = {}, onFullPolicyClick = {})
    }
}
