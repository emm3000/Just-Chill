package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun LoanNoteRow(note: String, onNoteChange: (String) -> Unit) {
    PropertyRow(icon = Icons.AutoMirrored.Outlined.Notes, label = "Nota") {
        UnderlineTextField(value = note, onValueChange = onNoteChange, placeholder = "Opcional")
    }
}

@PreviewAtom
@Composable
private fun LoanNoteRowPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            LoanNoteRow(note = "", onNoteChange = {})
        }
    }
}
