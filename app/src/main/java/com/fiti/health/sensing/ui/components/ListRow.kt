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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import com.fiti.health.sensing.ui.theme.FiTiBorders
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiDimensions
import com.fiti.health.sensing.ui.theme.FiTiMotion
import com.fiti.health.sensing.ui.theme.FiTiSpacing
import com.fiti.health.sensing.ui.theme.FiTiTypography
import com.fiti.health.sensing.ui.theme.LocalReducedMotion

/**
 * Navigational list row per DESIGN.md section 6.3 and Amendment A1 (chevron only, no static status value).
 */
@Composable
fun NavigationListRow(
    title: String,
    onClick: () -> Unit,
    onClickLabel: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val overlayColor by animateColorAsState(
        targetValue = if (isPressed) FiTiColors.surfacePressed else FiTiColors.transparent,
        animationSpec = FiTiMotion.fastSpec(reducedMotion),
        label = "navRowOverlay",
    )
    val focusBorderColor by animateColorAsState(
        targetValue = if (isFocused) FiTiColors.focusRing else FiTiColors.transparent,
        animationSpec = FiTiMotion.fastSpec(reducedMotion),
        label = "navRowFocusBorder",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = FiTiDimensions.listRowMinHeight)
            .background(overlayColor)
            .border(
                width = FiTiBorders.focus,
                color = focusBorderColor,
                shape = RectangleShape,
            )
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
            .padding(
                horizontal = FiTiSpacing.space4,
                vertical = FiTiSpacing.space3,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = FiTiTypography.bodyEmphasis.copy(color = FiTiColors.inkPrimary),
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(FiTiSpacing.space1))
                BasicText(
                    text = subtitle,
                    style = FiTiTypography.caption.copy(color = FiTiColors.inkSecondary),
                )
            }
        }
        Spacer(modifier = Modifier.width(FiTiSpacing.space3))
        DisclosureChevron(color = FiTiColors.inkTertiary)
    }
}

/**
 * Switch list row per DESIGN.md sections 6.3 and 6.4.
 *
 * The entire row acts as a single `Role.Switch` toggleable surface with >= 56dp height and
 * reflows vertically at fontScale >= 1.5x so labels never clip.
 */
@Composable
fun SwitchListRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val isHighFontScale = LocalDensity.current.fontScale >= FiTiDimensions.fontScaleReflowThreshold
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val overlayColor by animateColorAsState(
        targetValue = if (isPressed && enabled) FiTiColors.surfacePressed else FiTiColors.transparent,
        animationSpec = FiTiMotion.fastSpec(reducedMotion),
        label = "switchRowOverlay",
    )
    val focusBorderColor by animateColorAsState(
        targetValue = if (isFocused) FiTiColors.focusRing else FiTiColors.transparent,
        animationSpec = FiTiMotion.fastSpec(reducedMotion),
        label = "switchRowFocusBorder",
    )

    val titleColor = if (enabled) FiTiColors.inkPrimary else FiTiColors.inkDisabled
    val subtitleColor = if (enabled) FiTiColors.inkSecondary else FiTiColors.inkDisabled

    val rowModifier = modifier
        .fillMaxWidth()
        .heightIn(min = FiTiDimensions.listRowMinHeight)
        .background(overlayColor)
        .border(
            width = FiTiBorders.focus,
            color = focusBorderColor,
            shape = RectangleShape,
        )
        .focusable(interactionSource = interactionSource)
        .toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = interactionSource,
            indication = null,
            onValueChange = onCheckedChange,
        )
        .padding(
            horizontal = FiTiSpacing.space4,
            vertical = FiTiSpacing.space3,
        )

    if (isHighFontScale) {
        Column(modifier = rowModifier) {
            BasicText(
                text = title,
                style = FiTiTypography.bodyEmphasis.copy(color = titleColor),
            )
            Spacer(modifier = Modifier.height(FiTiSpacing.space1))
            BasicText(
                text = subtitle,
                style = FiTiTypography.caption.copy(color = subtitleColor),
            )
            Spacer(modifier = Modifier.height(FiTiSpacing.space2))
            FiTiSwitch(
                checked = checked,
                enabled = enabled,
                pressed = isPressed,
            )
        }
    } else {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = title,
                    style = FiTiTypography.bodyEmphasis.copy(color = titleColor),
                )
                Spacer(modifier = Modifier.height(FiTiSpacing.space1))
                BasicText(
                    text = subtitle,
                    style = FiTiTypography.caption.copy(color = subtitleColor),
                )
            }
            Spacer(modifier = Modifier.width(FiTiSpacing.space3))
            FiTiSwitch(
                checked = checked,
                enabled = enabled,
                pressed = isPressed,
            )
        }
    }
}
