package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = ElegantPurple,
    secondary = ElegantRedAccent,
    tertiary = ElegantCyanAccent,
    background = DarkBg,
    surface = DarkSurface,
    onBackground = TextWhite,
    onSurface = TextWhite
  )

private val LightColorScheme = DarkColorScheme // Force sophisticated dark for high immersion

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Default to true for immersive live simulation
  dynamicColor: Boolean = false, // Disable dynamic colors to preserve our sophisticated branding
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
