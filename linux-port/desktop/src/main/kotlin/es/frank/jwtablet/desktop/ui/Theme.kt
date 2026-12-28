package es.frank.jwtablet.desktop.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.sp

/** Literata cargada desde recursos del classpath JVM para escritorio Linux. */
val Literata = FontFamily(
    Font(resource = "font/literata_regular.ttf", weight = FontWeight.Normal, style = FontStyle.Normal),
    Font(resource = "font/literata_italic.ttf", weight = FontWeight.Normal, style = FontStyle.Italic),
    Font(resource = "font/literata_medium.ttf", weight = FontWeight.Medium, style = FontStyle.Normal),
    Font(resource = "font/literata_medium_italic.ttf", weight = FontWeight.Medium, style = FontStyle.Italic),
    Font(resource = "font/literata_semibold.ttf", weight = FontWeight.SemiBold, style = FontStyle.Normal),
)

private val Base = Typography()

val TipografiaJw = Typography(
    displayLarge = Base.displayLarge.copy(fontFamily = Literata),
    displayMedium = Base.displayMedium.copy(fontFamily = Literata),
    displaySmall = Base.displaySmall.copy(fontFamily = Literata),
    headlineLarge = Base.headlineLarge.copy(fontFamily = Literata, fontWeight = FontWeight.Medium),
    headlineMedium = Base.headlineMedium.copy(fontFamily = Literata, fontWeight = FontWeight.Medium),
    headlineSmall = Base.headlineSmall.copy(fontFamily = Literata, fontWeight = FontWeight.Medium),
    titleLarge = Base.titleLarge.copy(fontFamily = Literata, fontWeight = FontWeight.SemiBold),
    titleMedium = Base.titleMedium.copy(fontFamily = Literata, fontWeight = FontWeight.SemiBold),
    titleSmall = Base.titleSmall.copy(fontFamily = Literata, fontWeight = FontWeight.Medium),
    bodyLarge = Base.bodyLarge.copy(fontFamily = Literata, lineHeight = 26.sp, letterSpacing = 0.sp),
    bodyMedium = Base.bodyMedium.copy(fontFamily = Literata, lineHeight = 22.sp, letterSpacing = 0.sp),
    bodySmall = Base.bodySmall.copy(fontFamily = Literata, lineHeight = 18.sp, letterSpacing = 0.1.sp),
)

// Paleta «Alba»: lino, tinta y lapislázuli con dorado (idéntica a Android).
private val Alba = lightColorScheme(
    primary = Color(0xFF3F5E8E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E2F2),
    onPrimaryContainer = Color(0xFF16263E),
    secondary = Color(0xFFB98B4C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF2E3CB),
    onSecondaryContainer = Color(0xFF3C2B12),
    tertiary = Color(0xFF3F6B5C),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF7F2E9),
    onBackground = Color(0xFF2B241D),
    surface = Color(0xFFF7F2E9),
    onSurface = Color(0xFF2B241D),
    surfaceVariant = Color(0xFFEDE7DB),
    onSurfaceVariant = Color(0xFF6B6258),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF8F1),
    surfaceContainer = Color(0xFFF2ECE1),
    surfaceContainerHigh = Color(0xFFECE5D8),
    surfaceContainerHighest = Color(0xFFE6DECF),
    outline = Color(0xFF8E8577),
    outlineVariant = Color(0xFFD8D2C6),
    error = Color(0xFFB3261E),
)

@Suppress("unused")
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
fun JwDesktopTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Alba,
        typography = TipografiaJw,
        content = content,
    )
}
