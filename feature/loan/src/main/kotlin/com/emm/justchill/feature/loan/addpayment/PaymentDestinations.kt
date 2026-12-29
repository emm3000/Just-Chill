package com.emm.justchill.feature.loan.addpayment

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.scrollThumb
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun PaymentDestinations(destinations: List<String>, modifier: Modifier = Modifier) {
    val scroll: ScrollState = rememberScrollState()

    Box(contentAlignment = Alignment.BottomStart, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().scrollThumb(scroll).verticalScroll(scroll)) {
            destinations.forEach { destination: String ->
                Text(
                    text = destination,
                    style = LocalEmmType.current.bodyM,
                    color = LocalEmmColors.current.textSecondary,
                )
            }
        }
    }
}

@PreviewAtom
@Composable
private fun PaymentDestinationsPreview() {
    EmmTheme {
        PaymentDestinations(
            destinations = listOf(
                "S/\u00A0125.00 a Entradas al concierto",
                "S/\u00A075.00 a Almuerzo de cumpleaños",
            ),
        )
    }
}
