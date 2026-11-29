package com.fiti.health.sensing.ui.theme

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * FiTi Health design tokens matching DESIGN.md (M1a.1 + M1b Amendments A1-A3).
 *
 * All Color(0x...), .dp, and .sp literals in app/src/main/java live exclusively in this file
 * (the only literals allowed outside this file are 0.dp and Dp.Hairline, enforced by
 * :app:verifyDesignSystemGuards).
 */
object FiTiColors {
    val black: Color = Color(0xFF000000)
    val graphite: Color = Color(0xFF1C1C1E)
    val white: Color = Color(0xFFF5F5F7)

    val surfaceCanvas: Color = black
    val surfaceGrouped: Color = graphite
    val surfacePressed: Color = white.copy(alpha = 0.12f)
    val surfacePrimaryPressed: Color = white.copy(alpha = 0.88f)
    val transparent: Color = Color.Transparent

    val inkPrimary: Color = white
    val inkOnInverted: Color = black
    val inkSecondary: Color = white.copy(alpha = 0.72f)
    val inkTertiary: Color = white.copy(alpha = 0.56f)
    val inkDisabled: Color = white.copy(alpha = 0.48f)

    val borderSubtle: Color = white.copy(alpha = 0.16f)
    val borderControl: Color = white.copy(alpha = 0.38f)
    val focusRing: Color = white
}

object FiTiSpacing {
    val space1: Dp = 4.dp
    val space2: Dp = 8.dp
    val space3: Dp = 12.dp
    val space4: Dp = 16.dp
    val space5: Dp = 20.dp
    val space6: Dp = 24.dp
    val space8: Dp = 32.dp
    val space12: Dp = 48.dp
}

object FiTiRadius {
    val radiusContainer: Dp = 12.dp
    val radiusControl: Dp = 8.dp
}

object FiTiBorders {
    val structural: Dp = Dp.Hairline
    val control: Dp = 1.dp
    val focus: Dp = 2.dp
    val focusOffset: Dp = 2.dp
}

object FiTiDimensions {
    val minTouchTarget: Dp = 48.dp
    val listRowMinHeight: Dp = 56.dp
    val chevronSize: Dp = 16.dp
    val chevronStrokeWidth: Dp = 1.5.dp

    val switchTrackWidth: Dp = 50.dp
    val switchTrackHeight: Dp = 30.dp
    val switchThumbOffSize: Dp = 22.dp
    val switchThumbOnSize: Dp = 24.dp
    val switchThumbOffInset: Dp = 4.dp
    val switchThumbOnInset: Dp = 3.dp
    val switchThumbPressedStretch: Dp = 2.dp

    val segmentedTrackMinHeight: Dp = 56.dp
    val segmentedSegmentMinHeight: Dp = 48.dp
    val segmentedTickVerticalInset: Dp = 12.dp

    val buttonMinHeight: Dp = 52.dp
    val buttonVerticalPadding: Dp = 14.dp

    val tabBarMinHeight: Dp = 56.dp
    val tabIndicatorHeight: Dp = 2.dp
    val tabIndicatorWidth: Dp = 32.dp
    val tabVerticalPadding: Dp = 10.dp

    const val fontScaleReflowThreshold: Float = 1.5f
}

object FiTiTypography {
    val fontFamily: FontFamily = FontFamily.SansSerif

    val largeTitle: TextStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = 32.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
    )

    val sectionHeader: TextStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    )

    val bodyEmphasis: TextStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
    )

    val body: TextStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    )

    val caption: TextStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    )

    val tabLabel: TextStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    )

    val tabLabelSelected: TextStyle = tabLabel.copy(fontWeight = FontWeight.SemiBold)
}

object FiTiMotion {
    const val springSnappyDampingRatio: Float = Spring.DampingRatioNoBouncy
    const val springSnappyStiffness: Float = Spring.StiffnessMedium
    const val durationFastMs: Int = 150
    const val durationStandardMs: Int = 180
    const val durationInstantMs: Int = 0

    fun <T> snappySpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap(durationInstantMs)
        } else {
            spring(
                dampingRatio = springSnappyDampingRatio,
                stiffness = springSnappyStiffness,
            )
        }

    fun <T> fastSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap(durationInstantMs)
        } else {
            tween(
                durationMillis = durationFastMs,
                easing = FastOutSlowInEasing,
            )
        }

    fun <T> standardSpec(reducedMotion: Boolean): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap(durationInstantMs)
        } else {
            tween(
                durationMillis = durationStandardMs,
                easing = FastOutSlowInEasing,
            )
        }
}

val LocalReducedMotion = staticCompositionLocalOf { false }

private fun readAnimatorDurationScale(contentResolver: ContentResolver): Float =
    try {
        Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f,
        )
    } catch (_: SecurityException) {
        1.0f
    }

@Composable
fun FiTiTheme(
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val contentResolver = context.contentResolver
    var animatorDurationScale by remember(contentResolver) {
        mutableFloatStateOf(readAnimatorDurationScale(contentResolver))
    }

    DisposableEffect(contentResolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                animatorDurationScale = readAnimatorDurationScale(contentResolver)
            }
        }
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        contentResolver.registerContentObserver(uri, false, observer)
        animatorDurationScale = readAnimatorDurationScale(contentResolver)
        onDispose {
            contentResolver.unregisterContentObserver(observer)
        }
    }

    CompositionLocalProvider(
        LocalReducedMotion provides (animatorDurationScale == 0f),
        content = content,
    )
}
