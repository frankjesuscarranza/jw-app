package es.frank.jwtablet.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.sp

/** Literata: serif hecha para leer libros en pantalla, cargada desde recursos JVM. */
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

// «Alba de noche»: la misma identidad con la luz apagada. Tinta cálida de fondo, papel en
// las letras y el lapislázuli aclarado para que los enlaces se lean.
private val AlbaDeNoche = darkColorScheme(
    primary = Color(0xFFA9C2EC),
    onPrimary = Color(0xFF14284A),
    primaryContainer = Color(0xFF30466B),
    onPrimaryContainer = Color(0xFFDCE6F7),
    secondary = Color(0xFFD9B27A),
    onSecondary = Color(0xFF3C2B12),
    secondaryContainer = Color(0xFF55421F),
    onSecondaryContainer = Color(0xFFF2E3CB),
    tertiary = Color(0xFFA5D0BF),
    onTertiary = Color(0xFF0C372B),
    background = Color(0xFF171410),
    onBackground = Color(0xFFE7E0D4),
    surface = Color(0xFF171410),
    onSurface = Color(0xFFE7E0D4),
    surfaceVariant = Color(0xFF2E2A24),
    onSurfaceVariant = Color(0xFFB9B0A2),
    surfaceContainerLowest = Color(0xFF25211B),
    surfaceContainerLow = Color(0xFF201C17),
    surfaceContainer = Color(0xFF1E1B16),
    surfaceContainerHigh = Color(0xFF2E2A23),
    surfaceContainerHighest = Color(0xFF38332B),
    outline = Color(0xFF8F8679),
    outlineVariant = Color(0xFF453F36),
    error = Color(0xFFF2B8B5),
)

/** El papel de cada tema, para la ventana de detrás. */
internal fun fondoDe(oscuro: Boolean): Color = (if (oscuro) AlbaDeNoche else Alba).background

/** Para los pocos colores que no salen de la paleta, como los de las secciones de Reuniones. */
internal val LocalOscuro = staticCompositionLocalOf { false }

@Composable
fun JwTheme(oscuro: Boolean = enOscuro(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalOscuro provides oscuro) {
        MaterialTheme(
            colorScheme = if (oscuro) AlbaDeNoche else Alba,
            typography = TipografiaJw,
            content = content,
        )
    }
}
