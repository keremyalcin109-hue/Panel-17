package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = A17PrimaryDark,
    onPrimary = A17OnPrimaryDark,
    primaryContainer = A17PrimaryContainerDark,
    onPrimaryContainer = A17OnPrimaryContainerDark,
    secondary = A17SecondaryDark,
    onSecondary = A17OnSecondaryDark,
    secondaryContainer = A17SecondaryContainerDark,
    onSecondaryContainer = A17OnSecondaryContainerDark,
    tertiary = A17TertiaryDark,
    onTertiary = A17OnTertiaryDark,
    tertiaryContainer = A17TertiaryContainerDark,
    onTertiaryContainer = A17OnTertiaryContainerDark,
    background = A17BackgroundDark,
    onBackground = A17OnSurfaceDark,
    surface = A17SurfaceDark,
    onSurface = A17OnSurfaceDark,
    onSurfaceVariant = A17OnSurfaceVariantDark,
    surfaceContainerLowest = A17SurfaceContainerLowestDark,
    surfaceContainerLow = A17SurfaceContainerLowDark,
    surfaceContainer = A17SurfaceContainerDark,
    surfaceContainerHigh = A17SurfaceContainerHighDark,
    surfaceContainerHighest = A17SurfaceContainerHighestDark,
    outline = A17OutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = A17PrimaryLight,
    onPrimary = A17OnPrimaryLight,
    primaryContainer = A17PrimaryContainerLight,
    onPrimaryContainer = A17OnPrimaryContainerLight,
    secondary = A17SecondaryLight,
    onSecondary = A17OnSecondaryLight,
    secondaryContainer = A17SecondaryContainerLight,
    onSecondaryContainer = A17OnSecondaryContainerLight,
    tertiary = A17TertiaryLight,
    onTertiary = A17OnTertiaryLight,
    tertiaryContainer = A17TertiaryContainerLight,
    onTertiaryContainer = A17OnTertiaryContainerLight,
    background = A17BackgroundLight,
    onBackground = A17OnSurfaceLight,
    surface = A17SurfaceLight,
    onSurface = A17OnSurfaceLight,
    onSurfaceVariant = A17OnSurfaceVariantLight,
    surfaceContainerLowest = A17SurfaceContainerLowestLight,
    surfaceContainerLow = A17SurfaceContainerLowLight,
    surfaceContainer = A17SurfaceContainerLight,
    surfaceContainerHigh = A17SurfaceContainerHighLight,
    surfaceContainerHighest = A17SurfaceContainerHighestLight,
    outline = A17OutlineLight
)

val PanelShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Immutable
data class PanelShadeTokens(
    val isDark: Boolean,
    val shadeBackdrop: Color,
    val notificationCard: Color,
    val tileInactive: Color,
    val tileActive: Color,
    val tileActiveContent: Color,
    val tileActiveSecondaryText: Color,
    val sliderTrack: Color,
    val sliderFill: Color,
    val sliderIconOnFill: Color,
    val dividerSoft: Color,
    val batteryHealthy: Color,
    val batteryLow: Color
)

val LocalPanelShadeTokens = staticCompositionLocalOf {
    PanelShadeTokens(
        isDark = true,
        shadeBackdrop = Color(0xCC0D1017),
        notificationCard = Color(0xFF1D2230),
        tileInactive = Color(0xFF232939),
        tileActive = A17PrimaryDark,
        tileActiveContent = A17OnPrimaryDark,
        tileActiveSecondaryText = A17OnPrimaryDark.copy(alpha = 0.78f),
        sliderTrack = Color(0xFF282F42),
        sliderFill = A17PrimaryDark,
        sliderIconOnFill = A17OnPrimaryDark,
        dividerSoft = Color(0x33FFFFFF),
        batteryHealthy = A17BatteryCharging,
        batteryLow = A17BatteryLow
    )
}

@Composable
fun Panel17Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    shadeTransparency: Float = 0.86f,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val backdropAlpha = shadeTransparency.coerceIn(0.60f, 0.98f)
    val tokens = if (darkTheme) {
        PanelShadeTokens(
            isDark = true,
            shadeBackdrop = colorScheme.surfaceContainerLowest.copy(alpha = backdropAlpha),
            notificationCard = colorScheme.surfaceContainer.copy(alpha = 0.92f),
            tileInactive = colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
            tileActive = colorScheme.primaryContainer,
            tileActiveContent = colorScheme.onPrimaryContainer,
            tileActiveSecondaryText = colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
            sliderTrack = colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
            sliderFill = colorScheme.primary,
            sliderIconOnFill = colorScheme.onPrimary,
            dividerSoft = colorScheme.outline.copy(alpha = 0.25f),
            batteryHealthy = A17BatteryCharging,
            batteryLow = A17BatteryLow
        )
    } else {
        PanelShadeTokens(
            isDark = false,
            shadeBackdrop = colorScheme.surfaceContainerLow.copy(alpha = backdropAlpha),
            notificationCard = colorScheme.surfaceContainerLowest.copy(alpha = 0.95f),
            tileInactive = colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
            tileActive = colorScheme.primaryContainer,
            tileActiveContent = colorScheme.onPrimaryContainer,
            tileActiveSecondaryText = colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
            sliderTrack = colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
            sliderFill = colorScheme.primary,
            sliderIconOnFill = colorScheme.onPrimary,
            dividerSoft = colorScheme.outline.copy(alpha = 0.22f),
            batteryHealthy = Color(0xFF0F8B6D),
            batteryLow = Color(0xFFC62828)
        )
    }

    CompositionLocalProvider(LocalPanelShadeTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PanelTypography,
            shapes = PanelShapes,
            content = content
        )
    }
}
