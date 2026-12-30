package es.frank.jwtablet.ui

import es.frank.jwtablet.plataforma.Preferencias
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/**
 * Cómo se ve la app: el tamaño de la letra al leer y el tema. Vale para todas las
 * pantallas, se guarda en las preferencias y cambia al momento, sin reiniciar nada.
 */
object Apariencia {
    const val LETRA_DE_SERIE = 20f
    const val PASO = 2f
    private val LETRAS = 14f..34f

    var letra by mutableFloatStateOf(LETRA_DE_SERIE)
        private set
    var tema by mutableStateOf(Tema.CLARO)
        private set
    private var prefs: Preferencias? = null

    fun preparar(prefs: Preferencias) {
        this.prefs = prefs
        letra = prefs.leerFlotante("letra", LETRA_DE_SERIE).coerceIn(LETRAS)
        tema = Tema.entries.firstOrNull { it.name == prefs.leerTexto("tema") } ?: Tema.CLARO
    }

    fun cambiarLetra(cuanto: Float) = ponerLetra(letra + cuanto)

    fun ponerLetra(tamano: Float) {
        letra = tamano.coerceIn(LETRAS)
        prefs?.guardarFlotante("letra", letra)
    }

    fun elegirTema(nuevo: Tema) {
        tema = nuevo
        prefs?.guardarTexto("tema", nuevo.name)
    }

    /** Ctrl y +, − o 0, como en un navegador. Dice si la tecla era suya. */
    fun conTecla(tecla: Key): Boolean {
        when (tecla) {
            Key.Plus, Key.Equals, Key.NumPadAdd -> cambiarLetra(PASO)
            Key.Minus, Key.NumPadSubtract -> cambiarLetra(-PASO)
            Key.Zero, Key.NumPad0 -> ponerLetra(LETRA_DE_SERIE)
            else -> return false
        }
        return true
    }

    val puedeCrecer get() = letra < LETRAS.endInclusive
    val puedeMenguar get() = letra > LETRAS.start
}

/** Si toca pintar en oscuro. */
@Composable
fun enOscuro(): Boolean = when (Apariencia.tema) {
    Tema.CLARO -> false
    Tema.OSCURO -> true
    Tema.SISTEMA -> isSystemInDarkTheme()
}

/**
 * Lo que se lee dentro sale al tamaño de letra elegido. Va alrededor del texto y no de la
 * pantalla entera: los botones y las cabeceras se quedan como están.
 */
@Composable
fun ConLetraElegida(contenido: @Composable () -> Unit) {
    val base = LocalDensity.current
    val escala = Apariencia.letra / Apariencia.LETRA_DE_SERIE
    val propia = remember(base, escala) { Density(base.density, base.fontScale * escala) }
    CompositionLocalProvider(LocalDensity provides propia, content = contenido)
}

/** «A−  20  A+». */
@Composable
fun SelectorDeLetra(modifier: Modifier = Modifier) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BotonDeLetra("A−", T.letraMasPequena, Apariencia.puedeMenguar) { Apariencia.cambiarLetra(-Apariencia.PASO) }
        Text(
            text = "${Apariencia.letra.toInt()}",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(34.dp),
        )
        BotonDeLetra("A+", T.letraMasGrande, Apariencia.puedeCrecer) { Apariencia.cambiarLetra(Apariencia.PASO) }
    }
}

@Composable
private fun BotonDeLetra(texto: String, descripcion: String, activo: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = activo,
        shape = RoundedCornerShape(10.dp),
        color = scheme.surfaceContainerHigh,
        contentColor = if (activo) scheme.onSurface else scheme.onSurface.copy(alpha = 0.38f),
    ) {
        Text(
            texto,
            Modifier.padding(horizontal = 18.dp, vertical = 11.dp).semantics { contentDescription = descripcion },
            style = MaterialTheme.typography.titleSmall,
        )
    }
}
