package com.fiti.health.sensing.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.fiti.health.sensing.ui.theme.FiTiBorders
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiDimensions
import com.fiti.health.sensing.ui.theme.FiTiMotion
import com.fiti.health.sensing.ui.theme.FiTiRadius
import com.fiti.health.sensing.ui.theme.FiTiSpacing
import com.fiti.health.sensing.ui.theme.FiTiTypography
import com.fiti.health.sensing.ui.theme.LocalReducedMotion

/**
 * Full-width start-aligned button per DESIGN.md section 6.6.
 *
 * Disabled buttons remain focusable by TalkBack with `Role.Button`, `disabled()`, and
 * `stateDescription = "Disabled"`, while remaining non-clickable with zero press overlay or haptics.
 */
@Composable
fun FiTiButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val containerShape = RoundedCornerShape(FiTiRadius.radiusContainer)
    val fillColor by animateColorAsState(
        targetValue = when {
            !enabled -> FiTiColors.surfaceGrouped
            isPressed -> FiTiColors.surfacePrimaryPressed
            else -> FiTiColors.inkPrimary
        },
        animationSpec = FiTiMotion.fastSpec(reducedMotion),
        label = "buttonFillColor",
    )
    val labelColor = if (enabled) FiTiColors.inkOnInverted else FiTiColors.inkDisabled
    val borderWidth = if (enabled) 0.dp else FiTiBorders.control
    val borderColor = if (enabled) FiTiColors.transparent else FiTiColors.borderControl
    val focusBorderColor by animateColorAsState(
        targetValue = if (isFocused) FiTiColors.focusRing else FiTiColors.transparent,
        animationSpec = FiTiMotion.fastSpec(reducedMotion),
        label = "buttonFocusRing",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = FiTiBorders.focus,
                color = focusBorderColor,
                shape = containerShape,
            )
            .padding(if (isFocused) FiTiBorders.focusOffset else 0.dp)
            .heightIn(min = FiTiDimensions.buttonMinHeight)
            .clip(containerShape)
            .background(fillColor)
            .border(
                width = borderWidth,
                color = borderColor,
                shape = containerShape,
            )
            .focusable(interactionSource = interactionSource)
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier.semantics(mergeDescendants = true) {
                        role = Role.Button
                        disabled()
                        stateDescription = "Disabled"
                    }
                },
            )
            .padding(
                horizontal = FiTiSpacing.space4,
                vertical = FiTiDimensions.buttonVerticalPadding,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(
            text = label,
            style = FiTiTypography.bodyEmphasis.copy(color = labelColor),
        )
    }
}
