package com.fiti.health.sensing.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.fiti.health.sensing.ui.theme.FiTiDimensions

/**
 * Simple geometric disclosure chevron (>) drawn directly with Compose Canvas.
 * No bundled icon packs or drawable assets are used.
 */
@Composable
fun DisclosureChevron(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(FiTiDimensions.chevronSize)) {
        val strokePx = FiTiDimensions.chevronStrokeWidth.toPx()
        val startX = size.width * 0.34f
        val endX = size.width * 0.68f
        val topY = size.height * 0.22f
        val midY = size.height * 0.50f
        val bottomY = size.height * 0.78f

        drawLine(
            color = color,
            start = Offset(startX, topY),
            end = Offset(endX, midY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(endX, midY),
            end = Offset(startX, bottomY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Simple geometric back chevron (<) drawn directly with Compose Canvas.
 */
@Composable
fun BackChevron(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(FiTiDimensions.chevronSize)) {
        val strokePx = FiTiDimensions.chevronStrokeWidth.toPx()
        val leftX = size.width * 0.32f
        val rightX = size.width * 0.66f
        val topY = size.height * 0.22f
        val midY = size.height * 0.50f
        val bottomY = size.height * 0.78f

        drawLine(
            color = color,
            start = Offset(rightX, topY),
            end = Offset(leftX, midY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(leftX, midY),
            end = Offset(rightX, bottomY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
    }
}
