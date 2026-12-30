package es.frank.jwtablet.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** Lo que miden de alto las barras de arriba, para que dos que van juntas queden a la par. */
internal val ALTO_DE_BARRA = 62.dp

/**
 * El azul de las barras de arriba, de los títulos de paneles y burbujas y de la pestaña elegida.
 * El resto de la barra de pestañas no lo lleva: serían dos franjas azules y pesaría demasiado.
 */
internal fun azulDeBarra(oscuro: Boolean): Color = if (oscuro) Color(0xFF2B4168) else Color(0xFF3F5E8E)

/** La paleta dentro de una barra: letras e iconos blancos, y botones un punto más claros. */
private fun paletaDeBarra(papel: ColorScheme, oscuro: Boolean): ColorScheme {
    val azul = azulDeBarra(oscuro)
    val blanco = Color.White
    val boton = lerp(azul, blanco, 0.13f)
    return papel.copy(
        primary = blanco,
        onPrimary = azul,
        // Lo elegido se hunde en el azul; de noche, que ya es oscuro, se aclara.
        primaryContainer = if (oscuro) Color(0xFF4F73AE) else Color(0xFF263F66),
        onPrimaryContainer = blanco,
        background = azul,
        onBackground = blanco,
        surface = azul,
        onSurface = blanco,
        surfaceVariant = boton,
        onSurfaceVariant = lerp(azul, blanco, 0.88f),
        surfaceContainerLowest = boton,
        surfaceContainerLow = boton,
        surfaceContainer = boton,
        surfaceContainerHigh = boton,
        surfaceContainerHighest = boton,
        outline = lerp(azul, blanco, 0.5f),
        outlineVariant = lerp(azul, blanco, 0.25f),
    )
}

/** La paleta de fuera de la barra, para los menús que se abren desde ella. */
private val LocalPapel = staticCompositionLocalOf<ColorScheme?> { null }

/**
 * Una barra azul con las letras blancas. Lo que va dentro no tiene que saberlo: usa los
 * colores del tema de siempre, que aquí son otros. Un menú que se abra desde ella va en
 * [EnPapel], para que tenga los colores normales.
 */
@Composable
internal fun BarraAzul(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    val papel = LocalPapel.current ?: MaterialTheme.colorScheme
    val oscuro = LocalOscuro.current
    val paleta = remember(papel, oscuro) { paletaDeBarra(papel, oscuro) }
    CompositionLocalProvider(LocalPapel provides papel) {
        MaterialTheme(colorScheme = paleta, shapes = MaterialTheme.shapes, typography = MaterialTheme.typography) {
            Surface(modifier.fillMaxWidth(), color = paleta.surface, contentColor = paleta.onSurface, content = contenido)
        }
    }
}

@Composable
internal fun EnPapel(contenido: @Composable () -> Unit) {
    val papel = LocalPapel.current ?: return contenido()
    CompositionLocalProvider(LocalPapel provides null) {
        MaterialTheme(colorScheme = papel, shapes = MaterialTheme.shapes, typography = MaterialTheme.typography) {
            CompositionLocalProvider(LocalContentColor provides papel.onSurface, content = contenido)
        }
    }
}
