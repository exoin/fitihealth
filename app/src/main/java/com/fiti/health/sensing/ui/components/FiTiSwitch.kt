package com.fiti.health.sensing.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.fiti.health.sensing.ui.theme.FiTiBorders
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiDimensions
import com.fiti.health.sensing.ui.theme.FiTiMotion
import com.fiti.health.sensing.ui.theme.LocalReducedMotion
import kotlin.math.roundToInt

/**
 * Monochrome capsule switch visual per DESIGN.md section 6.4.
 *
 * When embedded in [SwitchListRow], the row owns the `Modifier.toggleable(role = Role.Switch)`
 * semantics and touch target so TalkBack announces a single merged switch row.
 */
@Composable
fun FiTiSwitch(
    checked: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    pressed: Boolean = false,
) {
    val reducedMotion = LocalReducedMotion.current
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = FiTiMotion.snappySpec(reducedMotion),
        label = "switchThumbProgress",
    )

    val trackColor by animateColorAsState(
        targetValue = when {
            checked && enabled -> FiTiColors.inkPrimary
            checked && !enabled -> FiTiColors.inkDisabled
            else -> FiTiColors.surfaceGrouped
        },
        animationSpec = FiTiMotion.snappySpec(reducedMotion),
        label = "switchTrackColor",
    )

    val trackBorderColor = if (checked) {
        FiTiColors.transparent
    } else {
        FiTiColors.borderControl
    }

    val thumbColor = when {
        checked -> FiTiColors.inkOnInverted
        enabled -> FiTiColors.inkSecondary
        else -> FiTiColors.inkDisabled
    }

    val baseThumbSize = if (checked) {
        FiTiDimensions.switchThumbOnSize
    } else {
        FiTiDimensions.switchThumbOffSize
    }
    val thumbWidth by animateDpAsState(
        targetValue = if (pressed && enabled) {
            baseThumbSize + FiTiDimensions.switchThumbPressedStretch
        } else {
            baseThumbSize
        },
        animationSpec = FiTiMotion.snappySpec(reducedMotion),
        label = "switchThumbWidth",
    )
    val thumbInset = if (checked) {
        FiTiDimensions.switchThumbOnInset
    } else {
        FiTiDimensions.switchThumbOffInset
    }

    Box(
        modifier = modifier
            .size(
                width = FiTiDimensions.switchTrackWidth,
                height = FiTiDimensions.switchTrackHeight,
            )
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = if (checked) 0.dp else FiTiBorders.control,
                color = trackBorderColor,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        val travelRange = FiTiDimensions.switchTrackWidth - thumbWidth - thumbInset - thumbInset
        Box(
            modifier = Modifier
                .offset {
                    val xPx = (thumbInset.toPx() + travelRange.toPx() * thumbProgress).roundToInt()
                    IntOffset(x = xPx, y = 0)
                }
                .size(width = thumbWidth, height = baseThumbSize)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}
