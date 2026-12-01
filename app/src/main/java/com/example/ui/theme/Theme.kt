package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.ThemeMode

data class VitalifeExtendedColors(
    val isDark: Boolean,
    val glassBg: Color,
    val glassBorder: Color,
    val cyanAccent: Color,
    val blueAccent: Color,
    val violetAccent: Color,
    val mintSuccess: Color,
    val amberWarning: Color,
    val coralAlert: Color
)

val LocalVitalifeColors = staticCompositionLocalOf {
    VitalifeExtendedColors(
        isDark = true,
        glassBg = NavyCard.copy(alpha = 0.78f),
        glassBorder = NavyBorder.copy(alpha = 0.7f),
        cyanAccent = CyanPulse,
        blueAccent = ElectricBlue,
        violetAccent = VioletAura,
        mintSuccess = MintVital,
        amberWarning = AmberWarm,
        coralAlert = CoralSoft
    )
}

private val VitalifeDarkColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = NavyDeep,
    primaryContainer = NavyCardElevated,
    onPrimaryContainer = CyanPulse,
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF172D5E),
    onSecondaryContainer = TextPrimaryDark,
    tertiary = VioletAura,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF2B1C54),
    onTertiaryContainer = Color(0xFFDDD6FE),
    background = NavyDeep,
    onBackground = TextPrimaryDark,
    surface = NavySurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = NavyCard,
    onSurfaceVariant = TextSecondaryDark,
    outline = NavyBorder,
    error = CoralSoft,
    onError = NavyDeep
)

private val VitalifeLightColorScheme = lightColorScheme(
    primary = ElectricBlueDeep,
    onPrimary = Color.White,
    primaryContainer = IceCardElevated,
    onPrimaryContainer = ElectricBlueDeep,
    secondary = CyanDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9F4FC),
    onSecondaryContainer = TextPrimaryLight,
    tertiary = VioletDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = VioletDeep,
    background = IceBackground,
    onBackground = TextPrimaryLight,
    surface = IceSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = IceCardElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = IceBorder,
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val VitalifeShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun VitalifeTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    isBengali: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (useDark) VitalifeDarkColorScheme else VitalifeLightColorScheme
    val extended = if (useDark) {
        VitalifeExtendedColors(
            isDark = true,
            glassBg = NavyCard.copy(alpha = 0.78f),
            glassBorder = CyanPulse.copy(alpha = 0.22f),
            cyanAccent = CyanPulse,
            blueAccent = ElectricBlue,
            violetAccent = VioletAura,
            mintSuccess = MintVital,
            amberWarning = AmberWarm,
            coralAlert = CoralSoft
        )
    } else {
        VitalifeExtendedColors(
            isDark = false,
            glassBg = IceSurface.copy(alpha = 0.92f),
            glassBorder = ElectricBlueDeep.copy(alpha = 0.16f),
            cyanAccent = CyanDeep,
            blueAccent = ElectricBlueDeep,
            violetAccent = VioletDeep,
            mintSuccess = Color(0xFF059669),
            amberWarning = Color(0xFFD97706),
            coralAlert = Color(0xFFE11D48)
        )
    }

    CompositionLocalProvider(LocalVitalifeColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = vitalifeTypography(isBengali),
            shapes = VitalifeShapes,
            content = content
        )
    }
}
