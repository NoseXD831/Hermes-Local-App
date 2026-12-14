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
    primary = Color(0xFFFFC969),
    primaryContainer = Color(0xFF48351C),
    onPrimaryContainer = Color(0xFFFFE2B1),
    secondaryContainer = Color(0xFF49371E),
    onSecondaryContainer = Color(0xFFFFD58E),
    surfaceContainer = Color(0xFF20242A),
    surfaceContainerHigh = Color(0xFF292D34),
    surfaceContainerLow = Color(0xFF181B20),
    surfaceTint = Color(0xFFFFC969),
    onPrimary = OnHermesOrange,
    secondary = HermesOrangeDim,
    onSecondary = OnHermesOrange,
    background = Color(0xFF101216),
    onBackground = OnCarbonHigh,
    surface = Color(0xFF101216),
    onSurface = OnCarbonHigh,
    surfaceVariant = Carbon800,
    onSurfaceVariant = OnCarbonMedium,
    outline = Color(0xFF686C73),
    error = StatusError,
)

private val HermesLightColors = lightColorScheme(
    primary = Color(0xFF815100),
    primaryContainer = Color(0xFFFFE5B9),
    onPrimaryContainer = Color(0xFF382300),
    secondaryContainer = Color(0xFFFFE5B9),
    onSecondaryContainer = Color(0xFF543400),
    background = Color(0xFFFFFBF5),
    surface = Color(0xFFFFFBF5),
    surfaceContainer = Color(0xFFF4EFE7),
    surfaceContainerHigh = Color(0xFFEDE7DE),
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
