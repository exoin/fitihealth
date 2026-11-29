package com.fiti.health.sensing.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.fiti.health.sensing.ui.components.GroupedInsetList
import com.fiti.health.sensing.ui.components.LargeTitleHeader
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiSpacing
import com.fiti.health.sensing.ui.theme.FiTiTypography

internal const val CONSENT_DRAFT_PLACEHOLDER =
    "[DRAFT consent text, to be written with NGO and ethics input]"

/**
 * Read-only Consent screen pushed from Privacy > Consent record per DESIGN.md sections 7.1 and 8.2.
 * Nothing interactive except the Back control (and system Back).
 */
@Composable
fun ConsentScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        LargeTitleHeader(
            title = "Consent",
            backLabel = "Back",
            backContentDescription = "Back to Privacy",
            onBackClick = onBack,
        )

        GroupedInsetList(sectionHeader = "Study information") {
            BasicText(
                text = CONSENT_DRAFT_PLACEHOLDER,
                style = FiTiTypography.body.copy(color = FiTiColors.inkPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(FiTiSpacing.space5),
            )
        }

        Spacer(modifier = Modifier.height(FiTiSpacing.space6))
    }
}
