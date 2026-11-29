package com.fiti.health.sensing.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import com.fiti.health.sensing.ui.theme.FiTiBorders
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiRadius
import com.fiti.health.sensing.ui.theme.FiTiSpacing
import com.fiti.health.sensing.ui.theme.FiTiTypography

/**
 * Start-aligned empty state container per DESIGN.md section 6.7.
 */
@Composable
fun EmptyStateCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    val containerShape = RoundedCornerShape(FiTiRadius.radiusContainer)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FiTiSpacing.space4)
            .clip(containerShape)
            .background(FiTiColors.surfaceGrouped)
            .border(
                width = FiTiBorders.structural,
                color = FiTiColors.borderSubtle,
                shape = containerShape,
            )
            .semantics(mergeDescendants = true) {}
            .padding(FiTiSpacing.space5),
    ) {
        BasicText(
            text = title,
            style = FiTiTypography.bodyEmphasis.copy(color = FiTiColors.inkPrimary),
        )
        Spacer(modifier = Modifier.height(FiTiSpacing.space2))
        BasicText(
            text = body,
            style = FiTiTypography.body.copy(color = FiTiColors.inkSecondary),
        )
    }
}
