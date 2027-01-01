package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Brand orange-to-pink gradient matching reference UI
val ObsessOrange = Color(0xFFFF7A2F)
val ObsessCoral = Color(0xFFFF4F52)
val ObsessPink = Color(0xFFFF2E7E)

val ObsessGradientBrush = Brush.linearGradient(
    colors = listOf(ObsessOrange, ObsessCoral, ObsessPink)
)

// Deep obsidian-charcoal palette (default)
val CharcoalBackground = Color(0xFF0D0D11)
val CharcoalSurface = Color(0xFF131318)
val CharcoalSurfaceVariant = Color(0xFF1A1A21)
val CharcoalSurfaceHigh = Color(0xFF23232C)
val CharcoalOutline = Color(0xFF2A2A35)
val CharcoalTextPrimary = Color(0xFFF8F6F5)
val CharcoalTextSecondary = Color(0xFF9E9DAE)

// Crisp warm light palette
val LightBackground = Color(0xFFF8F6F4)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF0ECE8)
val LightSurfaceHigh = Color(0xFFE6E0DA)
val LightOutline = Color(0xFFD9D1C9)
val LightTextPrimary = Color(0xFF16151A)
val LightTextSecondary = Color(0xFF5D5A66)

// Semantic status colors
val FocusedGreen = Color(0xFF22C55E)
val DistractedRose = Color(0xFFFF4D6D)
val NeutralSlate = Color(0xFF8B8FA3)
val FreezeIce = Color(0xFF58C7FA)
val WarningAmber = Color(0xFFF59E0B)
val RankObsessedGold = Color(0xFFFFB703)
val EmergencyRedBg = Color(0xFF241414)
val EmergencyRedBorder = Color(0xFF5C2626)
