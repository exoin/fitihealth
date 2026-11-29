package com.fiti.health.sensing

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fiti.health.sensing.ui.FiTiHealthApp
import com.fiti.health.sensing.ui.theme.FiTiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies key nodes remain displayed at 200% font scale across all four screens (R-004).
 */
@RunWith(AndroidJUnit4::class)
class FiTiFontScaleUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun hasRole(role: Role): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    @Test
    fun keyNodesRemainDisplayedAt200PercentFontScaleOnAllScreens() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = baseDensity.density,
                    fontScale = 2.0f,
                ),
            ) {
                FiTiTheme {
                    FiTiHealthApp()
                }
            }
        }

        // Screen 1: Privacy Hub
        composeRule.onNodeWithText("Screen and sleep").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Consent record").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Pause collection").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Delete local data").performScrollTo().assertIsDisplayed()

        // Screen 2: Consent (pushed from Privacy)
        composeRule.onNodeWithText("Consent record").performScrollTo().performClick()
        composeRule.onNodeWithText("Consent").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("[DRAFT consent text, to be written with NGO and ethics input]")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back to Privacy").performScrollTo().performClick()

        // Screen 3: Daily Check-in
        composeRule.onNode(hasRole(Role.Tab) and hasText("Check-in")).performClick()
        composeRule.onNodeWithText("How are you feeling today?").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1 Not well").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("5 Well and connected").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Save check-in").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Saving is not available yet.").performScrollTo().assertIsDisplayed()

        // Screen 4: Audit Log
        composeRule.onNode(hasRole(Role.Tab) and hasText("Audit")).performClick()
        composeRule.onNodeWithText("Audit log").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("No entries yet").performScrollTo().assertIsDisplayed()
    }
}
