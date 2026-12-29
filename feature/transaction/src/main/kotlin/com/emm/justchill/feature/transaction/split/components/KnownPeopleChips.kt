package com.emm.justchill.feature.transaction.split.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.split.SplitSpendPage
import com.emm.justchill.feature.transaction.split.populatedSplitPage

private const val MOST_LINES: Int = 2

@Composable
internal fun KnownPeopleChips(
    page: SplitSpendPage.Splitting,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val offered: List<String> = page.offeredPeople
    val clickWhenStill: (() -> Unit) -> Unit = rememberClickWhenStill(offered)

    if (offered.isEmpty()) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        verticalArrangement = Arrangement.spacedBy(spacing.s2),
        maxLines = MOST_LINES,
        modifier = modifier.semantics { contentDescription = "Gente que ya conoces" },
    ) {
        offered.forEach { name: String ->
            EmmChip(
                label = name,
                onClick = { clickWhenStill { onClick(name) } },
                isSelected = page.takesPart(name),
            )
        }
    }
}

@PreviewAtom
@Composable
private fun KnownPeopleChipsPreview() {
    EmmTheme { KnownPeopleChips(page = populatedSplitPage(), onClick = {}) }
}
