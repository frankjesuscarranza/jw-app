package es.frank.jwtablet.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Papel cálido y tinta, con un acento terracota: pensado para leer mucho rato.
private val Claro = lightColorScheme(
    primary = Color(0xFF8C4A2F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF3DDD0),
    onPrimaryContainer = Color(0xFF3A1A0B),
    secondary = Color(0xFF6B5D4F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDE3D3),
    onSecondaryContainer = Color(0xFF2B231A),
    tertiary = Color(0xFF3F6B5C),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAF6EE),
    onBackground = Color(0xFF231F1A),
    surface = Color(0xFFFAF6EE),
    onSurface = Color(0xFF231F1A),
    surfaceVariant = Color(0xFFEFE8DB),
    onSurfaceVariant = Color(0xFF5E564B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F0E6),
    surfaceContainer = Color(0xFFF0EADE),
    surfaceContainerHigh = Color(0xFFEAE3D5),
    surfaceContainerHighest = Color(0xFFE4DCCD),
    outline = Color(0xFF8E8577),
    outlineVariant = Color(0xFFDDD4C4),
    error = Color(0xFFB3261E),
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFFE5A586),
    onPrimary = Color(0xFF4A2110),
    primaryContainer = Color(0xFF6B341E),
    onPrimaryContainer = Color(0xFFFFDBCB),
    secondary = Color(0xFFD3C4B2),
    onSecondary = Color(0xFF382E22),
    secondaryContainer = Color(0xFF4A4034),
    onSecondaryContainer = Color(0xFFF0E0CD),
    tertiary = Color(0xFFA5D0BF),
    onTertiary = Color(0xFF0C372B),
    background = Color(0xFF15130F),
    onBackground = Color(0xFFE9E2D6),
    surface = Color(0xFF15130F),
    onSurface = Color(0xFFE9E2D6),
    surfaceVariant = Color(0xFF2C2822),
    onSurfaceVariant = Color(0xFFBFB6A8),
    surfaceContainerLowest = Color(0xFF100E0B),
    surfaceContainerLow = Color(0xFF1C1915),
    surfaceContainer = Color(0xFF211E19),
    surfaceContainerHigh = Color(0xFF2B2822),
    surfaceContainerHighest = Color(0xFF36322C),
    outline = Color(0xFF8F8679),
    outlineVariant = Color(0xFF453F37),
    error = Color(0xFFF2B8B5),
)

@Composable
fun JwTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro,
        typography = TipografiaJw,
        content = content,
    )
}
