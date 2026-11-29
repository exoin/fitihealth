package com.fiti.health.sensing

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI tests for M1b navigation, controls, semantics, and disabled states (R-004).
 */
@RunWith(AndroidJUnit4::class)
class FiTiHealthUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun hasRole(role: Role): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    @Test
    fun appStartsOnPrivacyAndAllTabsAndConsentAreReachable() {
        // Starts on Privacy Hub
        composeRule.onNode(hasRole(Role.Tab) and hasText("Privacy")).assertIsSelected()
        composeRule.onNodeWithText("Collection").assertIsDisplayed()
        composeRule.onNodeWithText("Consent record").performScrollTo().assertIsDisplayed()

        // Open Consent from Consent record row, verify draft text, and return via Back control
        composeRule.onNodeWithText("Consent record").performClick()
        composeRule.onNodeWithText("Consent").assertIsDisplayed()
        composeRule.onNodeWithText("[DRAFT consent text, to be written with NGO and ethics input]")
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back to Privacy").performClick()
        composeRule.onNodeWithText("Collection").assertIsDisplayed()

        // Reopen Consent and return via system Back
        composeRule.onNodeWithText("Consent record").performScrollTo().performClick()
        composeRule.onNodeWithText("Consent").assertIsDisplayed()
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Collection").assertIsDisplayed()

        // Navigate to Check-in tab
        composeRule.onNode(hasRole(Role.Tab) and hasText("Check-in")).performClick()
        composeRule.onNode(hasRole(Role.Tab) and hasText("Check-in")).assertIsSelected()
        composeRule.onNodeWithText("How are you feeling today?").assertIsDisplayed()

        // Navigate to Audit tab
        composeRule.onNode(hasRole(Role.Tab) and hasText("Audit")).performClick()
        composeRule.onNode(hasRole(Role.Tab) and hasText("Audit")).assertIsSelected()
        composeRule.onNodeWithText("Audit log").assertIsDisplayed()
        composeRule.onNodeWithText("No entries yet").assertIsDisplayed()
        composeRule.onNodeWithText("Events will appear here once local recording is added.")
            .assertIsDisplayed()
    }

    @Test
    fun privacySwitchesAreDisabledOffWithRoleSwitchAndButtonsAreDisabled() {
        val sensors = listOf("Screen and sleep", "Location", "Activity", "Interaction")
        for (sensor in sensors) {
            composeRule.onNode(hasRole(Role.Switch) and hasText(sensor))
                .performScrollTo()
                .assertIsDisplayed()
                .assertIsNotEnabled()
                .assertIsOff()
        }

        composeRule.onNode(hasRole(Role.Button) and hasText("Pause collection"))
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsNotEnabled()

        composeRule.onNode(hasRole(Role.Button) and hasText("Delete local data"))
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsNotEnabled()

        composeRule.onNode(hasRole(Role.Tab) and hasText("Check-in")).performClick()
        composeRule.onNode(hasRole(Role.Button) and hasText("Save check-in"))
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsNotEnabled()
        composeRule.onNodeWithText("Saving is not available yet.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun checkInSegmentedSelectorSelectsEachStepWithAmendmentA2Semantics() {
        composeRule.onNode(hasRole(Role.Tab) and hasText("Check-in")).performClick()

        val expectedDescriptions = listOf(
            "1 of 5, Not well",
            "2 of 5",
            "3 of 5",
            "4 of 5",
            "5 of 5, Well and connected",
        )

        for (description in expectedDescriptions) {
            composeRule.onNode(hasRole(Role.RadioButton) and hasContentDescription(description))
                .performScrollTo()
                .performClick()
                .assertIsSelected()
        }

        composeRule.onNodeWithText("1 Not well").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("5 Well and connected").performScrollTo().assertIsDisplayed()
    }
}
