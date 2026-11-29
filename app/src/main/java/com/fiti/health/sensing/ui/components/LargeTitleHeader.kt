package com.fiti.health.sensing.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.fiti.health.sensing.ui.theme.FiTiBorders
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiDimensions
import com.fiti.health.sensing.ui.theme.FiTiMotion
import com.fiti.health.sensing.ui.theme.FiTiRadius
import com.fiti.health.sensing.ui.theme.FiTiSpacing
import com.fiti.health.sensing.ui.theme.FiTiTypography
import com.fiti.health.sensing.ui.theme.LocalReducedMotion

/**
 * Large-title screen header per DESIGN.md section 6.1.
 * Scrolls naturally with screen content (non-collapsing).
 */
@Composable
fun LargeTitleHeader(
    title: String,
    modifier: Modifier = Modifier,
    backLabel: String? = null,
    backContentDescription: String? = null,
    onBackClick: (() -> Unit)? = null,
) {
    val reducedMotion = LocalReducedMotion.current
    val hasBackControl = backLabel != null && onBackClick != null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FiTiSpacing.space4),
    ) {
        if (hasBackControl) {
            Spacer(modifier = Modifier.height(FiTiSpacing.space2))
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val isFocused by interactionSource.collectIsFocusedAsState()
            val backgroundColor by animateColorAsState(
                targetValue = if (isPressed) FiTiColors.surfacePressed else FiTiColors.transparent,
                animationSpec = FiTiMotion.fastSpec(reducedMotion),
                label = "backControlBackground",
            )
            val focusBorderColor by animateColorAsState(
                targetValue = if (isFocused) FiTiColors.focusRing else FiTiColors.transparent,
                animationSpec = FiTiMotion.fastSpec(reducedMotion),
                label = "backControlFocusBorder",
            )
            val shape = RoundedCornerShape(FiTiRadius.radiusControl)

            Row(
                modifier = Modifier
                    .sizeIn(
                        minWidth = FiTiDimensions.minTouchTarget,
                        minHeight = FiTiDimensions.minTouchTarget,
                    )
                    .clip(shape)
                    .background(backgroundColor)
                    .border(
                        width = FiTiBorders.focus,
                        color = focusBorderColor,
                        shape = shape,
                    )
                    .focusable(interactionSource = interactionSource)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onBackClick,
                    )
                    .semantics(mergeDescendants = true) {
                        if (backContentDescription != null) {
                            contentDescription = backContentDescription
                        }
                    }
                    .padding(end = FiTiSpacing.space4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackChevron(color = FiTiColors.inkSecondary)
                Spacer(modifier = Modifier.width(FiTiSpacing.space1))
                BasicText(
                    text = backLabel,
                    style = FiTiTypography.bodyEmphasis.copy(color = FiTiColors.inkSecondary),
                )
            }
            Spacer(modifier = Modifier.height(FiTiSpacing.space4))
        } else {
            Spacer(modifier = Modifier.height(FiTiSpacing.space8))
        }

        BasicText(
            text = title,
            style = FiTiTypography.largeTitle.copy(color = FiTiColors.inkPrimary),
            maxLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { heading() },
        )
        Spacer(modifier = Modifier.height(FiTiSpacing.space4))
    }
}
