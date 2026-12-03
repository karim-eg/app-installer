package com.karim_eg.installer.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Two colors only: indigo (primary) and amber (secondary, used for the ad badge).
val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF3B5BDB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E9FF),
    onPrimaryContainer = Color(0xFF16226B),
    secondary = Color(0xFFF59F00),
    onSecondary = Color(0xFF2B1A00),
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF181B26),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181B26),
    surfaceVariant = Color(0xFFECEEF6),
    onSurfaceVariant = Color(0xFF515670),
    outlineVariant = Color(0xFFDDE0EC),
)

val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF9DB0FF),
    onPrimary = Color(0xFF0E1A55),
    primaryContainer = Color(0xFF26357F),
    onPrimaryContainer = Color(0xFFDDE3FF),
    secondary = Color(0xFFFFC145),
    onSecondary = Color(0xFF2B1A00),
    background = Color(0xFF0E1016),
    onBackground = Color(0xFFE6E8F2),
    surface = Color(0xFF171A23),
    onSurface = Color(0xFFE6E8F2),
    surfaceVariant = Color(0xFF232734),
    onSurfaceVariant = Color(0xFFB0B5CC),
    outlineVariant = Color(0xFF2E3243),
)
