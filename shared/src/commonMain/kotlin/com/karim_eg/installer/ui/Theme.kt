package com.karim_eg.installer.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Two colors only: a near-black neutral and one green accent (Android green). The accent drives the
// bottom-nav selection, buttons, and the arrow in the app icon.
val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF3DDC84),
    onPrimary = Color(0xFF002111),
    primaryContainer = Color(0xFF0F2A1B),
    onPrimaryContainer = Color(0xFF9CF5C2),
    secondary = Color(0xFF3DDC84),
    onSecondary = Color(0xFF002111),
    background = Color(0xFF0B0D12),
    onBackground = Color(0xFFECEEF5),
    surface = Color(0xFF14171F),
    onSurface = Color(0xFFECEEF5),
    surfaceVariant = Color(0xFF1E222D),
    onSurfaceVariant = Color(0xFF9AA1B5),
    outlineVariant = Color(0xFF2A2F3C),
)

val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF00794A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F5E3),
    onPrimaryContainer = Color(0xFF002111),
    secondary = Color(0xFF00794A),
    onSecondary = Color.White,
    background = Color(0xFFF8F7F4),
    onBackground = Color(0xFF14171F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14171F),
    surfaceVariant = Color(0xFFEEECE7),
    onSurfaceVariant = Color(0xFF5B6070),
    outlineVariant = Color(0xFFDDDBD4),
)
