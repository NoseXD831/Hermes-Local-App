package com.hermeslocal.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

// Oscuro por defecto (pedido explícito). El esquema claro existe por completitud de
// Material 3 pero no es el modo principal de esta app.
private val HermesDarkColors = darkColorScheme(
    primary = Color(0xFFFFDA32),
    primaryContainer = Color(0xFF39330E),
    onPrimaryContainer = Color(0xFFFFF3B5),
    secondaryContainer = Color(0xFF49371E),
    onSecondaryContainer = Color(0xFFFFD58E),
    surfaceContainer = Color(0xFF171717),
    surfaceContainerHigh = Color(0xFF232323),
    surfaceContainerLow = Color(0xFF181B20),
    surfaceTint = Color(0xFFFFDA32),
    onPrimary = OnHermesOrange,
    secondary = HermesOrangeDim,
    onSecondary = OnHermesOrange,
    background = Color(0xFF000000),
    onBackground = OnCarbonHigh,
    surface = Color(0xFF000000),
    onSurface = OnCarbonHigh,
    surfaceVariant = Carbon800,
    onSurfaceVariant = OnCarbonMedium,
    outline = Color(0xFF686C73),
    error = StatusError,
)

private val HermesLightColors = lightColorScheme(
    primary = Color(0xFF815100),
    primaryContainer = Color(0xFFFFF1A0),
    onPrimaryContainer = Color(0xFF382300),
    secondaryContainer = Color(0xFFFFF1A0),
    onSecondaryContainer = Color(0xFF543400),
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF5F5F5),
    surfaceContainerHigh = Color(0xFFEEEEEE),
    surfaceContainerLow = Color(0xFFF9F5EF),
    onSurfaceVariant = Color(0xFF58534D),
    surfaceTint = Color(0xFF815100),
    onPrimary = Color.White,
    secondary = HermesOrange,
)

@Composable
fun HermesLocalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) HermesDarkColors else HermesLightColors
    val statusColors = DefaultHermesStatusColors // único set por ahora; ver HermesStatusColors.kt

    CompositionLocalProvider(LocalHermesStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HermesTypography,
            content = content,
        )
    }
}
