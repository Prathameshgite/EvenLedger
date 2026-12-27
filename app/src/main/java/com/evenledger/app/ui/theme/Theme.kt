package com.evenledger.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.evenledger.app.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = MintPrimaryLight,
    onPrimary = MintOnPrimaryLight,
    primaryContainer = MintPrimaryContainerLight,
    onPrimaryContainer = MintOnPrimaryContainerLight,
    secondary = MintSecondaryLight,
    onSecondary = MintOnSecondaryLight,
    secondaryContainer = MintSecondaryContainerLight,
    onSecondaryContainer = MintOnSecondaryContainerLight,
    tertiary = MintTertiaryLight,
    onTertiary = MintOnTertiaryLight,
    tertiaryContainer = MintTertiaryContainerLight,
    onTertiaryContainer = MintOnTertiaryContainerLight,
    background = MintBackgroundLight,
    onBackground = MintOnBackgroundLight,
    surface = MintSurfaceLight,
    onSurface = MintOnSurfaceLight,
    surfaceVariant = MintSurfaceVariantLight,
    onSurfaceVariant = MintOnSurfaceVariantLight,
    outline = MintOutlineLight,
    outlineVariant = MintOutlineVariantLight,
    surfaceContainerLowest = MintSurfaceContainerLowestLight,
    surfaceContainerLow = MintSurfaceContainerLowLight,
    surfaceContainer = MintSurfaceContainerLight,
    surfaceContainerHigh = MintSurfaceContainerHighLight,
    surfaceContainerHighest = MintSurfaceContainerHighestLight,
    error = MintErrorLight,
    onError = MintOnErrorLight,
    errorContainer = MintErrorContainerLight,
    onErrorContainer = MintOnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = MintPrimaryDark,
    onPrimary = MintOnPrimaryDark,
    primaryContainer = MintPrimaryContainerDark,
    onPrimaryContainer = MintOnPrimaryContainerDark,
    secondary = MintSecondaryDark,
    onSecondary = MintOnSecondaryDark,
    secondaryContainer = MintSecondaryContainerDark,
    onSecondaryContainer = MintOnSecondaryContainerDark,
    tertiary = MintTertiaryDark,
    onTertiary = MintOnTertiaryDark,
    tertiaryContainer = MintTertiaryContainerDark,
    onTertiaryContainer = MintOnTertiaryContainerDark,
    background = MintBackgroundDark,
    onBackground = MintOnBackgroundDark,
    surface = MintSurfaceDark,
    onSurface = MintOnSurfaceDark,
    surfaceVariant = MintSurfaceVariantDark,
    onSurfaceVariant = MintOnSurfaceVariantDark,
    outline = MintOutlineDark,
    outlineVariant = MintOutlineVariantDark,
    surfaceContainerLowest = MintSurfaceContainerLowestDark,
    surfaceContainerLow = MintSurfaceContainerLowDark,
    surfaceContainer = MintSurfaceContainerDark,
    surfaceContainerHigh = MintSurfaceContainerHighDark,
    surfaceContainerHighest = MintSurfaceContainerHighestDark,
    error = MintErrorDark,
    onError = MintOnErrorDark,
    errorContainer = MintErrorContainerDark,
    onErrorContainer = MintOnErrorContainerDark
)

@Immutable
data class LedgerSemanticColors(
    val owedToYou: Color,
    val owedToYouContainer: Color,
    val youOwe: Color,
    val youOweContainer: Color,
    val settled: Color,
    val settledContainer: Color
)

private val LightSemanticColors = LedgerSemanticColors(
    owedToYou = Color(0xFF0C7450),
    owedToYouContainer = Color(0xFFD5F5E7),
    youOwe = Color(0xFFB93F2B),
    youOweContainer = Color(0xFFFFE1DB),
    settled = Color(0xFF53665E),
    settledContainer = Color(0xFFE4ECE8)
)

private val DarkSemanticColors = LedgerSemanticColors(
    owedToYou = Color(0xFF6AE0B0),
    owedToYouContainer = Color(0xFF103B2C),
    youOwe = Color(0xFFFF907D),
    youOweContainer = Color(0xFF471F18),
    settled = Color(0xFF9FB0A9),
    settledContainer = Color(0xFF23302B)
)

val LocalLedgerColors = staticCompositionLocalOf { LightSemanticColors }

@Composable
fun EvenLedgerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val glassTokens = buildGlassTokens(
        isDark = darkTheme,
        colorScheme = colorScheme,
        useDynamicColor = useDynamicColor
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalLedgerColors provides semanticColors,
        LocalGlassTokens provides glassTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EvenLedgerTypography
        ) {
            CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides colorScheme.onBackground,
                content = content
            )
        }
    }
}
