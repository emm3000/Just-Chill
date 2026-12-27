package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun LoanPersonRows(personName: String, offeredPeople: List<String>, onPersonNameChange: (String) -> Unit) {
    Column {
        LoanInputRow(icon = Icons.Outlined.Person, label = "Persona", takesWholeRow = true) {
            UnderlineTextField(value = personName, onValueChange = onPersonNameChange, placeholder = "Ej. Juan")
        }
        offeredPeople.forEach { name ->
            PropertyRow(
                icon = Icons.Outlined.History,
                label = "Conocido",
                action = LabeledAction(label = "Usar este nombre", onClick = { onPersonNameChange(name) }),
            ) {
                PropertyValue(text = name)
            }
        }
    }
}

@PreviewAtom
@Composable
private fun LoanPersonRowsPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            LoanPersonRows(personName = "", offeredPeople = listOf("Juan", "María"), onPersonNameChange = {})
        }
    }
}
