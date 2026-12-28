package com.emm.justchill.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.ChevronTrailing
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.color
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun LoansSection(loans: LoansTotalUi, shouldSayReadFailed: Boolean, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isPressed: Boolean by interactionSource.collectIsPressedAsState()
    val rowBackground: Color = if (isPressed) colors.surface1 else Color.Transparent

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "Préstamos", modifier = Modifier.padding(top = spacing.s6))
        Hairline(insetStart = spacing.s4, insetEnd = spacing.s4)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = spacing.s12)
                .background(rowBackground)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClickLabel = "Ver préstamos",
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = spacing.s4, vertical = spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        ) {
            AccountsRowLayout(
                modifier = Modifier.weight(1f),
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.People,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(spacing.s5),
                    )
                },
                title = { Text(text = "Te deben", style = type.bodyL, color = colors.textPrimary) },
                amount = {
                    if (loans.isLoaded) {
                        Text(
                            text = loans.totalOwed,
                            style = type.amountM,
                            color = loansTotalTone(loans.totalOwedIsPositive).color(colors),
                            softWrap = false,
                        )
                    } else {
                        Spacer(Modifier)
                    }
                },
                subtitle = {
                    when {
                        loans.isLoaded -> Text(
                            text = loansSubtitle(loans.people),
                            style = type.labelM,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        shouldSayReadFailed -> Text(
                            text = unreadSentence("tus préstamos"),
                            style = type.bodyM,
                            color = colors.textSecondary,
                        )

                        else -> Spacer(Modifier)
                    }
                },
            )

            ChevronTrailing()
        }
    }
}

internal fun loansTotalTone(totalOwedIsPositive: Boolean): AmountTone =
    if (totalOwedIsPositive) AmountTone.Pos else AmountTone.Mute

internal fun loansSubtitle(people: List<String>): String = when (people.size) {
    0 -> "Nadie te debe"
    1 -> "1 persona · ${people.first()}"
    else -> "${people.size} personas · ${people.joinToString(", ")}"
}
