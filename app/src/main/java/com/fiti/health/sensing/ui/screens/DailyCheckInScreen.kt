package com.fiti.health.sensing.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.fiti.health.sensing.ui.components.FiTiButton
import com.fiti.health.sensing.ui.components.FiveStepSegmentedSelector
import com.fiti.health.sensing.ui.components.GroupedInsetList
import com.fiti.health.sensing.ui.components.LargeTitleHeader
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiSpacing
import com.fiti.health.sensing.ui.theme.FiTiTypography

/**
 * Daily Check-in screen (Tab 2) per DESIGN.md sections 7.3, 8.2, and Amendment A2.
 *
 * Selected step lives strictly in memory (`remember`) and resets on navigation away;
 * no fake persistence is implemented in M1b.
 */
@Composable
fun DailyCheckInScreen(
    modifier: Modifier = Modifier,
) {
    var selectedStep by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        LargeTitleHeader(title = "Check-in")

        GroupedInsetList(sectionHeader = "Today") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(FiTiSpacing.space4),
            ) {
                BasicText(
                    text = "How are you feeling today?",
                    style = FiTiTypography.bodyEmphasis.copy(color = FiTiColors.inkPrimary),
                )
                Spacer(modifier = Modifier.height(FiTiSpacing.space4))
                FiveStepSegmentedSelector(
                    selectedStep = selectedStep,
                    onSelectStep = { selectedStep = it },
                )
            }
        }

        Spacer(modifier = Modifier.height(FiTiSpacing.space6))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FiTiSpacing.space4),
        ) {
            FiTiButton(
                label = "Save check-in",
                enabled = false,
                onClick = {},
            )
            Spacer(modifier = Modifier.height(FiTiSpacing.space3))
            BasicText(
                text = "Saving is not available yet.",
                style = FiTiTypography.caption.copy(color = FiTiColors.inkTertiary),
            )
        }

        Spacer(modifier = Modifier.height(FiTiSpacing.space6))
    }
}
