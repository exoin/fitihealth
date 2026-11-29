package com.fiti.health.sensing

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fiti.health.sensing.ui.components.segmentSemanticsDescription
import com.fiti.health.sensing.ui.navigation.AppDestination
import com.fiti.health.sensing.ui.navigation.AppTab
import com.fiti.health.sensing.ui.screens.CONSENT_DRAFT_PLACEHOLDER
import com.fiti.health.sensing.ui.theme.FiTiBorders
import com.fiti.health.sensing.ui.theme.FiTiColors
import com.fiti.health.sensing.ui.theme.FiTiDimensions
import com.fiti.health.sensing.ui.theme.FiTiMotion
import com.fiti.health.sensing.ui.theme.FiTiRadius
import com.fiti.health.sensing.ui.theme.FiTiSpacing
import com.fiti.health.sensing.ui.theme.FiTiTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies every design token in FiTiTheme.kt matches DESIGN.md (M1a.1 + Amendments A1-A3) exactly (R-005).
 */
class DesignTokensUnitTest {

    @Test
    fun colorTokensMatchDesignSpecExactly() {
        assertEquals(Color(0xFF000000), FiTiColors.black)
        assertEquals(Color(0xFF1C1C1E), FiTiColors.graphite)
        assertEquals(Color(0xFFF5F5F7), FiTiColors.white)

        assertEquals(Color(0xFF000000), FiTiColors.surfaceCanvas)
        assertEquals(Color(0xFF1C1C1E), FiTiColors.surfaceGrouped)
        assertEquals(Color(0xFFF5F5F7).copy(alpha = 0.12f), FiTiColors.surfacePressed)
        assertEquals(Color(0xFFF5F5F7).copy(alpha = 0.88f), FiTiColors.surfacePrimaryPressed)

        assertEquals(Color(0xFFF5F5F7), FiTiColors.inkPrimary)
        assertEquals(Color(0xFF000000), FiTiColors.inkOnInverted)
        assertEquals(Color(0xFFF5F5F7).copy(alpha = 0.72f), FiTiColors.inkSecondary)
        assertEquals(Color(0xFFF5F5F7).copy(alpha = 0.56f), FiTiColors.inkTertiary)
        assertEquals(Color(0xFFF5F5F7).copy(alpha = 0.48f), FiTiColors.inkDisabled)

        assertEquals(Color(0xFFF5F5F7).copy(alpha = 0.16f), FiTiColors.borderSubtle)
        assertEquals(Color(0xFFF5F5F7).copy(alpha = 0.38f), FiTiColors.borderControl)
        assertEquals(Color(0xFFF5F5F7), FiTiColors.focusRing)
    }

    @Test
    fun spacingRadiusBorderAndComponentDimensionsMatchDesignSpec() {
        assertEquals(4.dp, FiTiSpacing.space1)
        assertEquals(8.dp, FiTiSpacing.space2)
        assertEquals(12.dp, FiTiSpacing.space3)
        assertEquals(16.dp, FiTiSpacing.space4)
        assertEquals(20.dp, FiTiSpacing.space5)
        assertEquals(24.dp, FiTiSpacing.space6)
        assertEquals(32.dp, FiTiSpacing.space8)
        assertEquals(48.dp, FiTiSpacing.space12)

        assertEquals(12.dp, FiTiRadius.radiusContainer)
        assertEquals(8.dp, FiTiRadius.radiusControl)

        assertEquals(Dp.Hairline, FiTiBorders.structural)
        assertEquals(1.dp, FiTiBorders.control)
        assertEquals(2.dp, FiTiBorders.focus)
        assertEquals(2.dp, FiTiBorders.focusOffset)

        assertEquals(48.dp, FiTiDimensions.minTouchTarget)
        assertEquals(56.dp, FiTiDimensions.listRowMinHeight)
        assertEquals(16.dp, FiTiDimensions.chevronSize)
        assertEquals(50.dp, FiTiDimensions.switchTrackWidth)
        assertEquals(30.dp, FiTiDimensions.switchTrackHeight)
        assertEquals(22.dp, FiTiDimensions.switchThumbOffSize)
        assertEquals(24.dp, FiTiDimensions.switchThumbOnSize)
        assertEquals(4.dp, FiTiDimensions.switchThumbOffInset)
        assertEquals(3.dp, FiTiDimensions.switchThumbOnInset)
        assertEquals(2.dp, FiTiDimensions.switchThumbPressedStretch)
        assertEquals(56.dp, FiTiDimensions.segmentedTrackMinHeight)
        assertEquals(48.dp, FiTiDimensions.segmentedSegmentMinHeight)
        assertEquals(52.dp, FiTiDimensions.buttonMinHeight)
        assertEquals(14.dp, FiTiDimensions.buttonVerticalPadding)
        assertEquals(56.dp, FiTiDimensions.tabBarMinHeight)
        assertEquals(2.dp, FiTiDimensions.tabIndicatorHeight)
        assertEquals(32.dp, FiTiDimensions.tabIndicatorWidth)
        assertEquals(1.5f, FiTiDimensions.fontScaleReflowThreshold, 0.0001f)
    }

    @Test
    fun typographyMatchesDesignSpecAndUsesSystemFontOnly() {
        assertEquals(FontFamily.SansSerif, FiTiTypography.fontFamily)

        assertEquals(32.sp, FiTiTypography.largeTitle.fontSize)
        assertEquals(FontWeight.SemiBold, FiTiTypography.largeTitle.fontWeight)
        assertEquals(38.sp, FiTiTypography.largeTitle.lineHeight)
        assertEquals((-0.5).sp, FiTiTypography.largeTitle.letterSpacing)

        assertEquals(13.sp, FiTiTypography.sectionHeader.fontSize)
        assertEquals(FontWeight.Medium, FiTiTypography.sectionHeader.fontWeight)
        assertEquals(18.sp, FiTiTypography.sectionHeader.lineHeight)
        assertEquals(0.2.sp, FiTiTypography.sectionHeader.letterSpacing)

        assertEquals(16.sp, FiTiTypography.bodyEmphasis.fontSize)
        assertEquals(FontWeight.Medium, FiTiTypography.bodyEmphasis.fontWeight)
        assertEquals(24.sp, FiTiTypography.bodyEmphasis.lineHeight)
        assertEquals((-0.1).sp, FiTiTypography.bodyEmphasis.letterSpacing)

        assertEquals(16.sp, FiTiTypography.body.fontSize)
        assertEquals(FontWeight.Normal, FiTiTypography.body.fontWeight)
        assertEquals(24.sp, FiTiTypography.body.lineHeight)
        assertEquals(0.sp, FiTiTypography.body.letterSpacing)

        assertEquals(14.sp, FiTiTypography.caption.fontSize)
        assertEquals(FontWeight.Normal, FiTiTypography.caption.fontWeight)
        assertEquals(20.sp, FiTiTypography.caption.lineHeight)
        assertEquals(0.sp, FiTiTypography.caption.letterSpacing)

        assertEquals(12.sp, FiTiTypography.tabLabel.fontSize)
        assertEquals(FontWeight.Medium, FiTiTypography.tabLabel.fontWeight)
        assertEquals(16.sp, FiTiTypography.tabLabel.lineHeight)
        assertEquals(0.1.sp, FiTiTypography.tabLabel.letterSpacing)
        assertEquals(FontWeight.SemiBold, FiTiTypography.tabLabelSelected.fontWeight)
    }

    @Test
    fun motionTokensAndReducedMotionFallbackMatchDesignSpec() {
        assertEquals(Spring.DampingRatioNoBouncy, FiTiMotion.springSnappyDampingRatio, 0.0001f)
        assertEquals(Spring.StiffnessMedium, FiTiMotion.springSnappyStiffness, 0.0001f)
        assertEquals(150, FiTiMotion.durationFastMs)
        assertEquals(180, FiTiMotion.durationStandardMs)
        assertEquals(0, FiTiMotion.durationInstantMs)

        val snappy = FiTiMotion.snappySpec<Float>(reducedMotion = false)
        assertTrue(snappy is SpringSpec<Float>)
        assertEquals(1.0f, (snappy as SpringSpec<Float>).dampingRatio, 0.0001f)
        assertEquals(1500f, snappy.stiffness, 0.0001f)

        val fast = FiTiMotion.fastSpec<Float>(reducedMotion = false)
        assertTrue(fast is TweenSpec<Float>)
        assertEquals(150, (fast as TweenSpec<Float>).durationMillis)

        val standard = FiTiMotion.standardSpec<Float>(reducedMotion = false)
        assertTrue(standard is TweenSpec<Float>)
        assertEquals(180, (standard as TweenSpec<Float>).durationMillis)

        assertTrue(FiTiMotion.snappySpec<Float>(reducedMotion = true) is SnapSpec<Float>)
        assertTrue(FiTiMotion.fastSpec<Float>(reducedMotion = true) is SnapSpec<Float>)
        assertTrue(FiTiMotion.standardSpec<Float>(reducedMotion = true) is SnapSpec<Float>)
    }

    @Test
    fun navigationDefaultsAndAmendmentA2LabelsMatchSpec() {
        assertEquals(AppDestination.Privacy, AppDestination.initial)
        assertEquals(AppTab.Privacy, AppDestination.Privacy.activeTab)
        assertEquals(AppTab.CheckIn, AppDestination.CheckIn.activeTab)
        assertEquals(AppTab.Audit, AppDestination.Audit.activeTab)
        assertNull(AppDestination.Consent.activeTab)

        assertEquals(
            "[DRAFT consent text, to be written with NGO and ethics input]",
            CONSENT_DRAFT_PLACEHOLDER,
        )

        assertEquals("1 of 5, Not well", segmentSemanticsDescription(1))
        assertEquals("2 of 5", segmentSemanticsDescription(2))
        assertEquals("3 of 5", segmentSemanticsDescription(3))
        assertEquals("4 of 5", segmentSemanticsDescription(4))
        assertEquals("5 of 5, Well and connected", segmentSemanticsDescription(5))
    }
}
