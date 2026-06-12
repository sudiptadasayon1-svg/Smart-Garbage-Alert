package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = GeoPrimaryDark,
    secondary = GeoSecondaryDark,
    background = GeoBackgroundDark,
    surface = GeoSurfaceDark,
    onPrimary = GeoOnPrimaryDark,
    onSecondary = GeoOnSecondaryDark,
    onBackground = Color(0xFFE1E3DF),
    onSurface = Color(0xFFE1E3DF),
    primaryContainer = GeoPrimaryContainerDark,
    onPrimaryContainer = GeoOnPrimaryContainerDark,
    secondaryContainer = GeoSecondaryContainerDark,
    onSecondaryContainer = GeoOnSecondaryContainerDark
  )

private val LightColorScheme =
  lightColorScheme(
    primary = GeoPrimaryLight,
    secondary = GeoSecondaryLight,
    background = GeoBackgroundLight,
    surface = GeoSurfaceLight,
    onPrimary = GeoOnPrimaryLight,
    onSecondary = GeoOnSecondaryLight,
    onBackground = Color(0xFF191C1E),
    onSurface = Color(0xFF191C1E),
    primaryContainer = GeoPrimaryContainerLight,
    onPrimaryContainer = GeoOnPrimaryContainerLight,
    secondaryContainer = GeoSecondaryContainerLight,
    onSecondaryContainer = GeoOnSecondaryContainerLight,
    errorContainer = GeoErrorContainerLight,
    onErrorContainer = GeoOnErrorContainerLight
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Force clean brand theme
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}

