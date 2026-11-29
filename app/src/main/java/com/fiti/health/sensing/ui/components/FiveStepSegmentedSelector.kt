package com.fiti.health.sensing.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.fiti.health.sensing.ui.theme.FiTiBorders
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiDimensions
import com.fiti.health.sensing.ui.theme.FiTiMotion
import com.fiti.health.sensing.ui.theme.FiTiRadius
import com.fiti.health.sensing.ui.theme.FiTiSpacing
import com.fiti.health.sensing.ui.theme.FiTiTypography
import com.fiti.health.sensing.ui.theme.LocalReducedMotion
import kotlin.math.floor

private const val STEP_COUNT = 5

/**
 * Five-step segmented selector with the Tactile Detent Glide signature interaction
 * per DESIGN.md sections 4.4, 5, 6.5, and Amendment A2.
 *
 * Haptics: invokes `HapticFeedbackType.SegmentTick` ONLY when the selected step index changes.
 * In androidx.compose.ui:ui-android:1.13.0 (PlatformHapticFeedback.android.kt lines 39 & 46)
 * delegating to androidx.core:core:1.19.0 (HapticFeedbackConstantsCompat.java lines 326-335),
 * SegmentTick maps to HapticFeedbackConstants.SEGMENT_TICK on API 34+ and falls back
 * automatically to CONTEXT_CLICK on API 31-33.
 */
@Composable
fun FiveStepSegmentedSelector(
    selectedStep: Int?,
    onSelectStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    startAnchorLabel: String = "1 Not well",
    endAnchorLabel: String = "5 Well and connected",
) {
    val reducedMotion = LocalReducedMotion.current
    val hapticFeedback = LocalHapticFeedback.current
    val isHighFontScale = LocalDensity.current.fontScale >= FiTiDimensions.fontScaleReflowThreshold

    val currentSelectedStep by rememberUpdatedState(selectedStep)
    val currentOnSelectStep by rememberUpdatedState(onSelectStep)

    val thumbPosition = remember { Animatable(0f) }
    var hasInitializedThumb by remember { mutableIntStateOf(0) }
    var innerTrackWidthPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedStep, reducedMotion) {
        if (selectedStep != null) {
            val targetIndex = (selectedStep - 1).coerceIn(0, STEP_COUNT - 1).toFloat()
            if (hasInitializedThumb == 0 || reducedMotion) {
                thumbPosition.snapTo(targetIndex)
                hasInitializedThumb = 1
            } else {
                thumbPosition.animateTo(
                    targetValue = targetIndex,
                    animationSpec = FiTiMotion.snappySpec(reducedMotion = false),
                )
            }
        } else {
            hasInitializedThumb = 0
        }
    }

    fun selectIfChanged(step: Int) {
        if (!enabled) return
        val clamped = step.coerceIn(1, STEP_COUNT)
        if (currentSelectedStep != clamped) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
            currentOnSelectStep(clamped)
        }
    }

    val outerShape = RoundedCornerShape(FiTiRadius.radiusContainer)
    val segmentShape = RoundedCornerShape(FiTiRadius.radiusControl)
    val thumbColor = if (enabled) FiTiColors.inkPrimary else FiTiColors.inkDisabled

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = FiTiDimensions.segmentedTrackMinHeight)
                .clip(outerShape)
                .background(FiTiColors.surfaceGrouped)
                .border(
                    width = FiTiBorders.control,
                    color = FiTiColors.borderControl,
                    shape = outerShape,
                )
                .padding(FiTiSpacing.space1),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { innerTrackWidthPx = it.width }
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                if (innerTrackWidthPx > 0) {
                                    val stepWidth = innerTrackWidthPx.toFloat() / STEP_COUNT
                                    val step = floor(offset.x / stepWidth).toInt() + 1
                                    selectIfChanged(step)
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                if (innerTrackWidthPx > 0) {
                                    val stepWidth = innerTrackWidthPx.toFloat() / STEP_COUNT
                                    val step = floor(change.position.x / stepWidth).toInt() + 1
                                    selectIfChanged(step)
                                }
                            },
                        )
                    }
                    .drawBehind {
                        val segmentWidth = size.width / STEP_COUNT
                        val dividerStrokePx = FiTiBorders.structural.toPx().coerceAtLeast(1f)
                        val tickInsetPx = FiTiDimensions.segmentedTickVerticalInset.toPx()
                        val selectedIndex = selectedStep?.let { it - 1 }

                        for (dividerIndex in 1 until STEP_COUNT) {
                            val adjacentToActive = selectedIndex != null &&
                                (dividerIndex == selectedIndex || dividerIndex == selectedIndex + 1)
                            if (!adjacentToActive) {
                                val x = segmentWidth * dividerIndex
                                drawLine(
                                    color = FiTiColors.borderSubtle,
                                    start = Offset(x, tickInsetPx),
                                    end = Offset(x, (size.height - tickInsetPx).coerceAtLeast(tickInsetPx)),
                                    strokeWidth = dividerStrokePx,
                                )
                            }
                        }

                        if (selectedStep != null) {
                            val cornerPx = FiTiRadius.radiusControl.toPx()
                            drawRoundRect(
                                color = thumbColor,
                                topLeft = Offset(x = thumbPosition.value * segmentWidth, y = 0f),
                                size = Size(width = segmentWidth, height = size.height),
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                            )
                        }
                    }
                    .selectableGroup(),
            ) {
                for (step in 1..STEP_COUNT) {
                    val isSelected = selectedStep == step
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val isFocused by interactionSource.collectIsFocusedAsState()

                    val pressOverlay by animateColorAsState(
                        targetValue = if (isPressed && enabled && !isSelected) {
                            FiTiColors.surfacePressed
                        } else {
                            FiTiColors.transparent
                        },
                        animationSpec = FiTiMotion.fastSpec(reducedMotion),
                        label = "segmentPressOverlay_$step",
                    )
                    val focusBorderColor by animateColorAsState(
                        targetValue = if (isFocused) FiTiColors.focusRing else FiTiColors.transparent,
                        animationSpec = FiTiMotion.fastSpec(reducedMotion),
                        label = "segmentFocusBorder_$step",
                    )
                    val labelColor by animateColorAsState(
                        targetValue = when {
                            !enabled -> FiTiColors.inkDisabled
                            isSelected -> FiTiColors.inkOnInverted
                            selectedStep != null -> FiTiColors.inkSecondary
                            else -> FiTiColors.inkPrimary
                        },
                        animationSpec = FiTiMotion.fastSpec(reducedMotion),
                        label = "segmentLabelColor_$step",
                    )

                    val stepDescription = segmentSemanticsDescription(step)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = FiTiDimensions.segmentedSegmentMinHeight)
                            .clip(segmentShape)
                            .background(pressOverlay)
                            .border(
                                width = FiTiBorders.focus,
                                color = focusBorderColor,
                                shape = segmentShape,
                            )
                            .focusable(interactionSource = interactionSource)
                            .selectable(
                                selected = isSelected,
                                enabled = enabled,
                                role = Role.RadioButton,
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { selectIfChanged(step) },
                            )
                            .semantics {
                                contentDescription = stepDescription
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = step.toString(),
                            style = FiTiTypography.bodyEmphasis.copy(color = labelColor),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(FiTiSpacing.space2))

        if (isHighFontScale) {
            Column(modifier = Modifier.fillMaxWidth()) {
                BasicText(
                    text = startAnchorLabel,
                    style = FiTiTypography.caption.copy(color = FiTiColors.inkTertiary),
                )
                Spacer(modifier = Modifier.height(FiTiSpacing.space1))
                BasicText(
                    text = endAnchorLabel,
                    style = FiTiTypography.caption.copy(color = FiTiColors.inkTertiary),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(
                    text = startAnchorLabel,
                    style = FiTiTypography.caption.copy(color = FiTiColors.inkTertiary),
                )
                BasicText(
                    text = endAnchorLabel,
                    style = FiTiTypography.caption.copy(color = FiTiColors.inkTertiary),
                )
            }
        }
    }
}

internal fun segmentSemanticsDescription(step: Int): String = when (step) {
    1 -> "1 of 5, Not well"
    5 -> "5 of 5, Well and connected"
    else -> "$step of 5"
}
