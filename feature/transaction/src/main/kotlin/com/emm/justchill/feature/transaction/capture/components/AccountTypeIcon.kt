package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.domain.account.AccountType

internal val AccountType.icon: ImageVector
    get() = when (this) {
        AccountType.Bank -> Icons.Rounded.AccountBalance
        AccountType.Cash -> Icons.Rounded.Payments
        AccountType.CreditCard -> Icons.Rounded.CreditCard
        AccountType.Investment -> Icons.AutoMirrored.Rounded.TrendingUp
        AccountType.Wallet -> Icons.Rounded.Smartphone
    }
