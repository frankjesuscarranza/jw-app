package es.frank.jwtablet.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import es.frank.jwtablet.plataforma.EntornoPlataforma

/** Entorno de plataforma activo (rutas XDG, preferencias reactivas, xdg-open). */
val LocalEntorno = staticCompositionLocalOf<EntornoPlataforma> {
    error("EntornoPlataforma no provisto en CompositionLocal")
}

/** Registro ligero para que la tecla Escape en escritorio actúe como «Atrás» en subpantallas. */
object NavegacionAtras {
    private val manejadores = ArrayList<() -> Unit>()

    fun registrar(accion: () -> Unit): () -> Unit {
        manejadores.add(accion)
        return { manejadores.remove(accion) }
    }

    fun manejarEscape(): Boolean {
        val ultimo = manejadores.lastOrNull() ?: return false
        ultimo()
        return true
    }
}

/** Lo mismo para Ctrl+F: la pantalla que tenga un filtro a la vista lo recibe. */
object AtajoDeBuscar {
    private val manejadores = ArrayList<() -> Unit>()

    fun registrar(accion: () -> Unit): () -> Unit {
        manejadores.add(accion)
        return { manejadores.remove(accion) }
    }

    fun manejar(): Boolean {
        val ultimo = manejadores.lastOrNull() ?: return false
        ultimo()
        return true
    }
}

@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    if (!enabled) return
    DisposableEffect(onBack) {
        val quitar = NavegacionAtras.registrar(onBack)
        onDispose(quitar)
    }
}
