package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.transaction.SEARCH_RESULT_LIMIT
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun NewestResultsLine() {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Text(
        text = "Solo cuenta los $SEARCH_RESULT_LIMIT movimientos más recientes.",
        style = LocalEmmType.current.bodyM,
        color = LocalEmmColors.current.textSecondary,
        modifier = Modifier.padding(horizontal = spacing.s6, vertical = spacing.s2),
    )
}
