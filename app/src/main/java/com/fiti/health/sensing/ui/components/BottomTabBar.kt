package com.fiti.health.sensing.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.fiti.health.sensing.ui.navigation.AppTab
import com.fiti.health.sensing.ui.theme.FiTiBorders
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiDimensions
import com.fiti.health.sensing.ui.theme.FiTiMotion
import com.fiti.health.sensing.ui.theme.FiTiSpacing
import com.fiti.health.sensing.ui.theme.FiTiTypography
import com.fiti.health.sensing.ui.theme.LocalReducedMotion

/**
 * Three-tab text-only monochrome bottom tab bar per DESIGN.md section 6.8.
 */
@Composable
fun BottomTabBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val isHighFontScale = density.fontScale >= FiTiDimensions.fontScaleReflowThreshold
    val tabHorizontalPadding = if (isHighFontScale) FiTiSpacing.space1 else FiTiSpacing.space4
    val topDividerHeight = with(density) {
        if (FiTiBorders.structural == Dp.Hairline) 1.toDp() else FiTiBorders.structural
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(FiTiColors.surfaceGrouped)
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topDividerHeight)
                .background(FiTiColors.borderSubtle),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .heightIn(min = FiTiDimensions.tabBarMinHeight)
                .selectableGroup()
                .semantics { isTraversalGroup = true },
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val isFocused by interactionSource.collectIsFocusedAsState()

                val overlayColor by animateColorAsState(
                    targetValue = if (isPressed) FiTiColors.surfacePressed else FiTiColors.transparent,
                    animationSpec = FiTiMotion.fastSpec(reducedMotion),
                    label = "tabOverlay_${tab.name}",
                )
                val focusBorderColor by animateColorAsState(
                    targetValue = if (isFocused) FiTiColors.focusRing else FiTiColors.transparent,
                    animationSpec = FiTiMotion.fastSpec(reducedMotion),
                    label = "tabFocus_${tab.name}",
                )

                val textStyle = if (isSelected) {
                    FiTiTypography.tabLabelSelected.copy(color = FiTiColors.inkPrimary)
                } else {
                    FiTiTypography.tabLabel.copy(color = FiTiColors.inkSecondary)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = FiTiDimensions.tabBarMinHeight)
                        .background(overlayColor)
                        .border(
                            width = FiTiBorders.focus,
                            color = focusBorderColor,
                            shape = RectangleShape,
                        )
                        .focusable(interactionSource = interactionSource)
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectTab(tab) },
                        )
                        .padding(horizontal = tabHorizontalPadding),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .width(FiTiDimensions.tabIndicatorWidth)
                            .height(FiTiDimensions.tabIndicatorHeight)
                            .background(
                                if (isSelected) FiTiColors.inkPrimary else FiTiColors.transparent,
                            ),
                    )
                    BasicText(
                        text = tab.label,
                        style = textStyle,
                        maxLines = 2,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(vertical = FiTiDimensions.tabVerticalPadding),
                    )
                }
            }
        }
    }
}
