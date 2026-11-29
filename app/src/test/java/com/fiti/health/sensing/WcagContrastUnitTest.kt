package com.fiti.health.sensing

import androidx.compose.ui.graphics.Color
import com.fiti.health.sensing.ui.theme.FiTiColors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Computes WCAG 2.1 contrast ratios for every foreground/background pair in DESIGN.md section 10.1
 * and asserts all stated contrast minimums (4.5:1 for text including inkDisabled, 3.0:1 for borders) (R-005).
 */
class WcagContrastUnitTest {

    private data class ContrastCase(
        val name: String,
        val foreground: Color,
        val background: Color,
        val minimumRatio: Double,
    )

    @Test
    fun allDesignSpecPairsMeetWcagMinimums() {
        val pressedOnBlack = compositeOver(FiTiColors.surfacePressed, FiTiColors.surfaceCanvas)
        val pressedOnGraphite = compositeOver(FiTiColors.surfacePressed, FiTiColors.surfaceGrouped)

        val cases = listOf(
            // Text pairs (4.5:1 AA minimum; 7.0:1 AAA where specified in DESIGN.md 10.1)
            ContrastCase("inkPrimary on surfaceCanvas", FiTiColors.inkPrimary, FiTiColors.surfaceCanvas, 7.0),
            ContrastCase("inkPrimary on surfaceGrouped", FiTiColors.inkPrimary, FiTiColors.surfaceGrouped, 7.0),
            ContrastCase("inkPrimary on surfacePressed(Black)", FiTiColors.inkPrimary, pressedOnBlack, 7.0),
            ContrastCase("inkPrimary on surfacePressed(Graphite)", FiTiColors.inkPrimary, pressedOnGraphite, 7.0),
            ContrastCase("inkOnInverted on inkPrimary", FiTiColors.inkOnInverted, FiTiColors.inkPrimary, 7.0),

            ContrastCase("inkSecondary on surfaceCanvas", FiTiColors.inkSecondary, FiTiColors.surfaceCanvas, 7.0),
            ContrastCase("inkSecondary on surfaceGrouped", FiTiColors.inkSecondary, FiTiColors.surfaceGrouped, 7.0),
            ContrastCase("inkSecondary on surfacePressed(Black)", FiTiColors.inkSecondary, pressedOnBlack, 7.0),
            ContrastCase("inkSecondary on surfacePressed(Graphite)", FiTiColors.inkSecondary, pressedOnGraphite, 4.5),

            ContrastCase("inkTertiary on surfaceCanvas", FiTiColors.inkTertiary, FiTiColors.surfaceCanvas, 4.5),
            ContrastCase("inkTertiary on surfaceGrouped", FiTiColors.inkTertiary, FiTiColors.surfaceGrouped, 4.5),
            ContrastCase("inkTertiary on surfacePressed(Black)", FiTiColors.inkTertiary, pressedOnBlack, 4.5),
            ContrastCase("inkTertiary on surfacePressed(Graphite)", FiTiColors.inkTertiary, pressedOnGraphite, 4.5),

            // Strict FiTi Health rule: disabled text >= 4.5:1 on both #000000 and #1C1C1E
            ContrastCase("inkDisabled on surfaceCanvas", FiTiColors.inkDisabled, FiTiColors.surfaceCanvas, 4.5),
            ContrastCase("inkDisabled on surfaceGrouped", FiTiColors.inkDisabled, FiTiColors.surfaceGrouped, 4.5),

            // Interactive control borders & focus ring (WCAG 2.1 SC 1.4.11 >= 3.0:1)
            ContrastCase("borderControl on surfaceCanvas", FiTiColors.borderControl, FiTiColors.surfaceCanvas, 3.0),
            ContrastCase("borderControl on surfaceGrouped", FiTiColors.borderControl, FiTiColors.surfaceGrouped, 3.0),
            ContrastCase("focusRing on surfaceCanvas", FiTiColors.focusRing, FiTiColors.surfaceCanvas, 3.0),
            ContrastCase("focusRing on surfaceGrouped", FiTiColors.focusRing, FiTiColors.surfaceGrouped, 3.0),
        )

        for (case in cases) {
            val continuousFg = compositeOver(case.foreground, case.background)
            val continuousRatio = contrastRatio(continuousFg, case.background)
            assertTrue(
                "${case.name} (float): computed ratio $continuousRatio is below minimum ${case.minimumRatio}",
                continuousRatio >= case.minimumRatio,
            )

            val quantizedBg = quantize8Bit(case.background)
            val quantizedFg = quantize8Bit(compositeOver(case.foreground, quantizedBg))
            val quantizedRatio = contrastRatio(quantizedFg, quantizedBg)
            assertTrue(
                "${case.name} (8-bit sRGB): computed ratio $quantizedRatio is below minimum ${case.minimumRatio}",
                quantizedRatio >= case.minimumRatio,
            )
        }
    }

    private fun quantize8Bit(color: Color): Color {
        fun q(channel: Float): Float = kotlin.math.round(channel * 255f) / 255f
        return Color(red = q(color.red), green = q(color.green), blue = q(color.blue), alpha = 1f)
    }

    private fun compositeOver(foreground: Color, background: Color): Color {
        val alpha = foreground.alpha
        val inv = 1f - alpha
        return Color(
            red = foreground.red * alpha + background.red * inv,
            green = foreground.green * alpha + background.green * inv,
            blue = foreground.blue * alpha + background.blue * inv,
            alpha = 1f,
        )
    }

    private fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }

    private fun contrastRatio(c1: Color, c2: Color): Double {
        val l1 = relativeLuminance(c1)
        val l2 = relativeLuminance(c2)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }
}
