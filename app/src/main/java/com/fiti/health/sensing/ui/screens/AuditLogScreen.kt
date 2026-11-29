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
import androidx.compose.ui.Modifier
import com.fiti.health.sensing.ui.components.EmptyStateCard
import com.fiti.health.sensing.ui.components.GroupedInsetList
import com.fiti.health.sensing.ui.components.InsetDivider
import com.fiti.health.sensing.ui.components.LargeTitleHeader
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiSpacing
import com.fiti.health.sensing.ui.theme.FiTiTypography

data class AuditLogEntry(
    val title: String,
    val timestampLabel: String,
)

/**
 * Audit Log screen (Tab 3) per DESIGN.md sections 7.4 and 8.2.
 *
 * Renders the empty state strictly because the runtime `entries` list is empty (empty in M1b;
 * zero sample or placeholder entries).
 */
@Composable
fun AuditLogScreen(
    entries: List<AuditLogEntry> = emptyList(),
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        LargeTitleHeader(title = "Audit log")

        if (entries.isEmpty()) {
            EmptyStateCard(
                title = "No entries yet",
                body = "Events will appear here once local recording is added.",
            )
        } else {
            GroupedInsetList {
                entries.forEachIndexed { index, entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = FiTiSpacing.space4,
                                vertical = FiTiSpacing.space3,
                            ),
                    ) {
                        BasicText(
                            text = entry.title,
                            style = FiTiTypography.bodyEmphasis.copy(color = FiTiColors.inkPrimary),
                        )
                        Spacer(modifier = Modifier.height(FiTiSpacing.space1))
                        BasicText(
                            text = entry.timestampLabel,
                            style = FiTiTypography.caption.copy(color = FiTiColors.inkTertiary),
                        )
                    }
                    if (index < entries.lastIndex) {
                        InsetDivider()
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(FiTiSpacing.space6))
    }
}
