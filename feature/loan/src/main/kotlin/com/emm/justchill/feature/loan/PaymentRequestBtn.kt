package com.emm.justchill.feature.loan

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.IconBtn
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme

@Composable
internal fun PaymentRequestBtn(isEnabled: Boolean, onClick: () -> Unit) {
    IconBtn(
        icon = Icons.Outlined.IosShare,
        onClick = onClick,
        contentDescription = "Compartir mensaje para cobrar",
        enabled = isEnabled,
    )
}

@PreviewAtom
@Composable
private fun PaymentRequestBtnPreview() {
    EmmTheme { PaymentRequestBtn(isEnabled = true, onClick = {}) }
}
