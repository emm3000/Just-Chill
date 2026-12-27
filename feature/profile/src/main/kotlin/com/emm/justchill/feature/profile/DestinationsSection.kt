package com.emm.justchill.feature.profile

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.People
import androidx.compose.runtime.Composable

internal data class ProfileDestinationActions(val onCategoriesClick: () -> Unit, val onLoansClick: () -> Unit)

@Composable
internal fun DestinationsSection(categoriesLabel: String, destinations: ProfileDestinationActions) {
    ProfileSection(title = "Registro") {
        ProfileRow(
            icon = Icons.Outlined.Category,
            label = "Categorías",
            meta = categoriesLabel,
            isNavigable = true,
            onClick = destinations.onCategoriesClick,
        )
        ProfileRow(
            icon = Icons.Outlined.People,
            label = "Préstamos",
            isNavigable = true,
            onClick = destinations.onLoansClick,
        )
    }
}
