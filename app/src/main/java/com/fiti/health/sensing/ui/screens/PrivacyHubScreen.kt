package com.fiti.health.sensing.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.fiti.health.sensing.ui.components.FiTiButton
import com.fiti.health.sensing.ui.components.GroupedInsetList
import com.fiti.health.sensing.ui.components.InsetDivider
import com.fiti.health.sensing.ui.components.LargeTitleHeader
import com.fiti.health.sensing.ui.components.NavigationListRow
import com.fiti.health.sensing.ui.components.SectionHeaderText
import com.fiti.health.sensing.ui.components.SwitchListRow
import com.fiti.health.sensing.ui.theme.FiTiSpacing

private val SENSOR_ROWS = listOf(
    "Screen and sleep",
    "Location",
    "Activity",
    "Interaction",
)

private const val NOT_AVAILABLE_SUBTITLE = "Not available yet"

/**
 * Privacy Hub screen (Tab 1, app start screen) per DESIGN.md sections 7.2, 8.2, and Amendment A1.
 */
@Composable
fun PrivacyHubScreen(
    onOpenConsent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        LargeTitleHeader(title = "Privacy")

        GroupedInsetList(sectionHeader = "Collection") {
            SENSOR_ROWS.forEachIndexed { index, sensorTitle ->
                SwitchListRow(
                    title = sensorTitle,
                    subtitle = NOT_AVAILABLE_SUBTITLE,
                    checked = false,
                    enabled = false,
                    onCheckedChange = {},
                )
                if (index < SENSOR_ROWS.lastIndex) {
                    InsetDivider()
                }
            }
        }

        Spacer(modifier = Modifier.height(FiTiSpacing.space6))

        GroupedInsetList(sectionHeader = "Study") {
            NavigationListRow(
                title = "Consent record",
                onClick = onOpenConsent,
                onClickLabel = "Open Consent",
            )
        }

        Spacer(modifier = Modifier.height(FiTiSpacing.space6))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FiTiSpacing.space4),
        ) {
            SectionHeaderText(text = "Controls")
            Spacer(modifier = Modifier.height(FiTiSpacing.space2))
            FiTiButton(
                label = "Pause collection",
                enabled = false,
                onClick = {},
            )
            Spacer(modifier = Modifier.height(FiTiSpacing.space3))
            FiTiButton(
                label = "Delete local data",
                enabled = false,
                onClick = {},
            )
        }

        Spacer(modifier = Modifier.height(FiTiSpacing.space6))
    }
}
