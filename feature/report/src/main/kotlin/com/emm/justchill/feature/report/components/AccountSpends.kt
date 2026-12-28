package com.emm.justchill.feature.report.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.feature.report.AccountSpendUi
import com.emm.justchill.feature.report.ReportCopy
import com.emm.justchill.feature.report.unsignedFormatted

@Composable
internal fun AccountSpends(accounts: List<AccountSpendUi>) {
    if (accounts.isEmpty()) return

    SectionTitle(ReportCopy.ACCOUNTS)
    accounts.forEach { account: AccountSpendUi ->
        ListRow(
            title = account.name,
            secondLine = account.countText,
            end = RowEnd.Amount(account.spend.unsignedFormatted()),
            lead = { IconPlate(icon = account.icon) },
        )
    }
}

private val AccountSpendUi.icon: ImageVector
    get() = when (type) {
        AccountType.Bank -> Icons.Rounded.AccountBalance
        AccountType.Cash -> Icons.Rounded.Payments
        AccountType.CreditCard -> Icons.Rounded.CreditCard
        AccountType.Investment -> Icons.AutoMirrored.Rounded.TrendingUp
        AccountType.Wallet -> Icons.Rounded.Smartphone
        null -> Icons.Rounded.AccountBalanceWallet
    }
