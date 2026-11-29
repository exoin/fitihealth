package com.fiti.health.sensing.ui.navigation

import androidx.compose.runtime.saveable.Saver

enum class AppTab(val label: String) {
    Privacy("Privacy"),
    CheckIn("Check-in"),
    Audit("Audit"),
}

sealed interface AppDestination {
    data object Privacy : AppDestination
    data object CheckIn : AppDestination
    data object Audit : AppDestination
    data object Consent : AppDestination

    val activeTab: AppTab?
        get() = when (this) {
            Privacy -> AppTab.Privacy
            CheckIn -> AppTab.CheckIn
            Audit -> AppTab.Audit
            Consent -> null
        }

    companion object {
        val initial: AppDestination
            get() = Privacy

        fun fromTab(tab: AppTab): AppDestination = when (tab) {
            AppTab.Privacy -> Privacy
            AppTab.CheckIn -> CheckIn
            AppTab.Audit -> Audit
        }

        val saver: Saver<AppDestination, String> = Saver(
            save = { destination ->
                when (destination) {
                    Privacy -> "privacy"
                    CheckIn -> "check_in"
                    Audit -> "audit"
                    Consent -> "consent"
                }
            },
            restore = { saved ->
                when (saved) {
                    "check_in" -> CheckIn
                    "audit" -> Audit
                    "consent" -> Consent
                    else -> Privacy
                }
            },
        )
    }
}
