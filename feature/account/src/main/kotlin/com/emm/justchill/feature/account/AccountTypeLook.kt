package com.emm.justchill.feature.account

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.domain.account.AccountType

internal val accountTypesInOrder: List<AccountType> = listOf(
    AccountType.Cash,
    AccountType.Bank,
    AccountType.CreditCard,
    AccountType.Wallet,
    AccountType.Investment,
)

internal fun AccountType.toIcon(): ImageVector = when (this) {
    AccountType.Cash -> Icons.Rounded.Payments
    AccountType.Bank -> Icons.Rounded.AccountBalance
    AccountType.CreditCard -> Icons.Rounded.CreditCard
    AccountType.Wallet -> Icons.Rounded.Smartphone
    AccountType.Investment -> Icons.AutoMirrored.Rounded.TrendingUp
}

internal fun AccountType.toLabel(): String = when (this) {
    AccountType.Cash -> "Efectivo"
    AccountType.Bank -> "Banco"
    AccountType.CreditCard -> "Tarjeta"
    AccountType.Wallet -> "Billetera"
    AccountType.Investment -> "Inversión"
}
