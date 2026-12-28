package com.emm.justchill.feature.loan.addpayment

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.domain.loan.PaymentMethod

internal val PaymentMethod.icon: ImageVector
    get() = when (this) {
        PaymentMethod.Cash -> Icons.Rounded.Payments
        PaymentMethod.Transfer -> Icons.Rounded.SwapHoriz
    }
