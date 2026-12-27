package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun ProfileSection(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = LocalEmmSpacing.current.s6),
    ) {
        SectionHeader(title = title)
        content()
    }
}
