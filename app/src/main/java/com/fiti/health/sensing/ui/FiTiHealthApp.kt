package com.fiti.health.sensing.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.fiti.health.sensing.ui.components.BottomTabBar
import com.fiti.health.sensing.ui.navigation.AppDestination
import com.fiti.health.sensing.ui.screens.AuditLogEntry
import com.fiti.health.sensing.ui.screens.AuditLogScreen
import com.fiti.health.sensing.ui.screens.ConsentScreen
import com.fiti.health.sensing.ui.screens.DailyCheckInScreen
import com.fiti.health.sensing.ui.screens.PrivacyHubScreen
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiMotion
import com.fiti.health.sensing.ui.theme.LocalReducedMotion

/**
 * Root M1b navigation shell using plain Compose state (`rememberSaveable`) and `BackHandler`.
 * App starts on Privacy; Consent is pushed from Privacy > Consent record without the bottom tab bar.
 */
@Composable
fun FiTiHealthApp(
    initialDestination: AppDestination = AppDestination.initial,
    auditEntries: List<AuditLogEntry> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    var destination by rememberSaveable(stateSaver = AppDestination.saver) {
        mutableStateOf(initialDestination)
    }

    BackHandler(enabled = destination == AppDestination.Consent) {
        destination = AppDestination.Privacy
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FiTiColors.surfaceCanvas),
    ) {
        Crossfade(
            targetState = destination,
            animationSpec = FiTiMotion.standardSpec(reducedMotion),
            label = "appDestinationCrossfade",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { current ->
            when (current) {
                AppDestination.Privacy -> PrivacyHubScreen(
                    onOpenConsent = { destination = AppDestination.Consent },
                )
                AppDestination.CheckIn -> DailyCheckInScreen()
                AppDestination.Audit -> AuditLogScreen(entries = auditEntries)
                AppDestination.Consent -> ConsentScreen(
                    onBack = { destination = AppDestination.Privacy },
                )
            }
        }

        val activeTab = destination.activeTab
        if (activeTab != null) {
            BottomTabBar(
                selectedTab = activeTab,
                onSelectTab = { selectedTab ->
                    destination = AppDestination.fromTab(selectedTab)
                },
            )
        }
    }
}
