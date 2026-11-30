package com.fiti.health.sensing.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fiti.health.sensing.ui.theme.FiTiBorders
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiRadius
import com.fiti.health.sensing.ui.theme.FiTiSpacing
import com.fiti.health.sensing.ui.theme.FiTiTypography

/**
 * Grouped inset list container per DESIGN.md section 6.2.
 */
@Composable
fun GroupedInsetList(
    modifier: Modifier = Modifier,
    sectionHeader: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val containerShape = RoundedCornerShape(FiTiRadius.radiusContainer)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FiTiSpacing.space4),
    ) {
        if (sectionHeader != null) {
            SectionHeaderText(text = sectionHeader)
            Spacer(modifier = Modifier.height(FiTiSpacing.space2))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(containerShape)
                .background(FiTiColors.surfaceGrouped)
                .border(
                    width = FiTiBorders.structural,
                    color = FiTiColors.borderSubtle,
                    shape = containerShape,
                )
                .semantics { isTraversalGroup = true },
            content = content,
        )
    }
}

@Composable
fun SectionHeaderText(
    text: String,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text,
        style = FiTiTypography.sectionHeader.copy(color = FiTiColors.inkSecondary),
        modifier = modifier
            .fillMaxWidth()
            .semantics { heading() },
    )
}

@Composable
fun InsetDivider(
    modifier: Modifier = Modifier,
) {
    val dividerHeight = with(LocalDensity.current) {
        if (FiTiBorders.structural == Dp.Hairline) 1.toDp() else FiTiBorders.structural
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = FiTiSpacing.space4, end = 0.dp)
            .height(dividerHeight)
            .background(FiTiColors.borderSubtle),
    )
}
