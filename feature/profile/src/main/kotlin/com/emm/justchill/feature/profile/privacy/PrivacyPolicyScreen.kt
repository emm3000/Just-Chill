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
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val PRIVACY_PARAGRAPHS: List<String> = listOf(
    "Tu plata vive en tu celular. Sin cuenta, nada sale de él.",
    "Si creas una cuenta (opcional), guardamos tu correo para " +
        "identificarte. Tu data financiera —montos, categorías, movimientos— " +
        "no se sube a nuestros servidores: hoy tener cuenta no la respalda " +
        "ni la lleva entre tus celulares. No la vendemos ni la compartimos.",
    "Si exportas tu data a un archivo, tú decides qué hacer con él — " +
        "guardarlo, mandarlo o borrarlo.",
    "No usamos analytics ni cookies. La versión de Play Store reporta " +
        "solo crashes (Crashlytics), nunca tu data financiera.",
    "Si cambias de celular sin exportar primero, tu data se pierde — " +
        "pasa igual con cuenta o sin ella, porque tu data financiera no está " +
        "en nuestros servidores. Para recuperarla necesitas un archivo JSON " +
        "que hayas exportado tú.",
    "¿Quieres borrar tu cuenta y tu data del servidor? " +
        "Puedes hacerlo directo desde la app: Perfil → \"Eliminar cuenta\". " +
        "También puedes escribirnos a edgardo.emm20@gmail.com.",
)

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg),
    ) {
        JcTopBar(title = "Tu privacidad", left = { BackBtn(onClick = onBack) })
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.s4, vertical = spacing.s3),
            verticalArrangement = Arrangement.spacedBy(spacing.s4),
        ) {
            PRIVACY_PARAGRAPHS.forEach { paragraph: String ->
                Text(
                    text = paragraph,
                    style = LocalEmmType.current.bodyL,
                    color = LocalEmmColors.current.textPrimary,
                )
            }
        }
    }
}

@Preview
@Composable
private fun PrivacyPolicyScreenPreview() {
    EmmTheme {
        PrivacyPolicyScreen(onBack = {})
    }
}
