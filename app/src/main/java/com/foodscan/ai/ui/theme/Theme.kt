package com.foodscan.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foodscan.ai.domain.model.GlutenStatus
import com.foodscan.ai.domain.model.HealthGrade

object Brand {
    val Forest = Color(0xFF0F7B4F)
    val Mint = Color(0xFF3DDC97)
    val Ink = Color(0xFF0B1410)
    val Leaf = Color(0xFFC9F2DD)
}

/** Status colours used everywhere gluten status is shown. */
object StatusColors {
    val GlutenFree = Color(0xFF1E9E5A)
    val Contains = Color(0xFFD93A3A)
    val Possible = Color(0xFFF08C00)
    val Unknown = Color(0xFF8A949E)

    fun of(status: GlutenStatus): Color = when (status) {
        GlutenStatus.GLUTEN_FREE -> GlutenFree
        GlutenStatus.CONTAINS_GLUTEN -> Contains
        GlutenStatus.POSSIBLY_CONTAINS_GLUTEN -> Possible
        GlutenStatus.UNKNOWN -> Unknown
    }

    fun of(grade: HealthGrade?): Color = when (grade) {
        HealthGrade.EXCELLENT -> Color(0xFF1E9E5A)
        HealthGrade.GOOD -> Color(0xFF7CC242)
        HealthGrade.MODERATE -> Color(0xFFF2B705)
        HealthGrade.POOR -> Color(0xFFF08C00)
        HealthGrade.VERY_POOR -> Color(0xFFD93A3A)
        null -> Unknown
    }
}

private val LightColors = lightColorScheme(
    primary = Brand.Forest,
    onPrimary = Color.White,
    primaryContainer = Brand.Leaf,
    onPrimaryContainer = Color(0xFF00210F),
    secondary = Color(0xFF2E9C6E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F5E5),
    onSecondaryContainer = Color(0xFF00210F),
    tertiary = Color(0xFF3B6470),
    background = Color(0xFFF6FAF7),
    onBackground = Brand.Ink,
    surface = Color.White,
    onSurface = Brand.Ink,
    surfaceVariant = Color(0xFFE6EFE9),
    onSurfaceVariant = Color(0xFF3F4A44),
    surfaceContainer = Color(0xFFF0F6F2),
    surfaceContainerHigh = Color(0xFFE9F1EC),
    outline = Color(0xFF6F7A73),
    outlineVariant = Color(0xFFCAD5CE),
    error = Color(0xFFBA1A1A),
)

private val DarkColors = darkColorScheme(
    primary = Brand.Mint,
    onPrimary = Color(0xFF00391F),
    primaryContainer = Color(0xFF00522F),
    onPrimaryContainer = Brand.Leaf,
    secondary = Color(0xFF8BD8B1),
    onSecondary = Color(0xFF003822),
    secondaryContainer = Color(0xFF1E3A2C),
    onSecondaryContainer = Color(0xFFD6F5E5),
    tertiary = Color(0xFFA3CDDB),
    background = Brand.Ink,
    onBackground = Color(0xFFE1E8E3),
    surface = Color(0xFF121C17),
    onSurface = Color(0xFFE1E8E3),
    surfaceVariant = Color(0xFF1C2A23),
    onSurfaceVariant = Color(0xFFBFC9C2),
    surfaceContainer = Color(0xFF16221C),
    surfaceContainerHigh = Color(0xFF1D2B24),
    outline = Color(0xFF89938C),
    outlineVariant = Color(0xFF3F4A44),
    error = Color(0xFFFFB4AB),
)

private val AppTypography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Bold),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun FoodScanTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
