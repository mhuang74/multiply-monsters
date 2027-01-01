package com.mhuang.multiplymonsters.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Cream = Color(0xFFFFF6E8)
val Purple = Color(0xFF6C5CE7)
val PurpleSoft = Color(0xFFEDE9FF)
val Orange = Color(0xFFFFB84D)
val OrangeSoft = Color(0xFFFFF1DC)
val Teal = Color(0xFF37C9A6)
val TealSoft = Color(0xFFE4F8F2)
val Pink = Color(0xFFFF8FB8)
val PinkSoft = Color(0xFFFFE9F2)
val Mint = Color(0xFFB8F0D0)
val Ink = Color(0xFF2D2A4A)
val InkSoft = Color(0xFF6B6788)
val Coral = Color(0xFFFF7A6B)
val Gold = Color(0xFFFFD34E)

private val AppColors = lightColorScheme(
    primary = Purple,
    onPrimary = Color.White,
    primaryContainer = PurpleSoft,
    onPrimaryContainer = Ink,
    secondary = Orange,
    onSecondary = Color(0xFF3A2A00),
    secondaryContainer = OrangeSoft,
    onSecondaryContainer = Ink,
    tertiary = Teal,
    onTertiary = Color.White,
    tertiaryContainer = TealSoft,
    onTertiaryContainer = Ink,
    background = Cream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = PurpleSoft,
    onSurfaceVariant = InkSoft,
    error = Coral,
    onError = Color.White,
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Ink, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Ink, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink, lineHeight = 30.sp),
    titleMedium = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink, lineHeight = 26.sp),
    bodyLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Ink, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, color = InkSoft, lineHeight = 22.sp),
    labelLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink),
    labelMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = InkSoft),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun MultiplyMonstersTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
