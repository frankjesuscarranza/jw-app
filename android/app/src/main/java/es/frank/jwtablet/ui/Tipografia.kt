package es.frank.jwtablet.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import es.frank.jwtablet.R

/** Literata: serif hecha para leer libros en pantalla (la de Google Play Libros). */
val Literata = FontFamily(
    Font(R.font.literata_regular, FontWeight.Normal),
    Font(R.font.literata_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.literata_medium, FontWeight.Medium),
    Font(R.font.literata_medium_italic, FontWeight.Medium, FontStyle.Italic),
    Font(R.font.literata_semibold, FontWeight.SemiBold),
)

private val Base = Typography()

/**
 * Una sola voz en toda la app: títulos y texto en Literata; botones, rótulos
 * y la barra en la sans del sistema, para que los controles se distingan del papel.
 */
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
