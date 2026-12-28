package com.emm.justchill.core.ui.sheets

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun SheetTitle(text: String, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Text(
        text = text,
        style = LocalEmmType.current.headlineM,
        color = LocalEmmColors.current.textPrimary,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.s5)
            .padding(top = spacing.s1, bottom = spacing.s2)
            .semantics { heading() },
    )
}
