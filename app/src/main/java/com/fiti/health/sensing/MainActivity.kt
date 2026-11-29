package com.fiti.health.sensing

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

internal const val M0_SCREEN_TEXT = "FiTi Health M0"
internal const val M0_BACKGROUND_HEX = 0xFF000000L
internal const val M0_TEXT_HEX = 0xFFF5F5F7L

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FiTiHealthM0Screen()
        }
    }
}

@Composable
fun FiTiHealthM0Screen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(M0_BACKGROUND_HEX)),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = M0_SCREEN_TEXT,
            style = TextStyle(color = Color(M0_TEXT_HEX)),
        )
    }
}
