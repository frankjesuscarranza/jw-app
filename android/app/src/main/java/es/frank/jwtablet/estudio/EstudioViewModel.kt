package es.frank.jwtablet.estudio

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import java.time.LocalDate

enum class Vista { SEMANA, PLAN, TEMAS, CONSTANCIA }

/** Formulario de tema abierto: para una semana concreta o, sin ella, para guardar una idea. */
data class Eleccion(val lunes: LocalDate?)

class EstudioViewModel(app: Application) : AndroidViewModel(app) {
    private val almacen = AlmacenEstudios.get(app)
    val cuaderno = almacen.cuaderno
    val errorAlGuardar = almacen.error

    var vista by mutableStateOf(Vista.SEMANA)
        private set

    /** Estudio abierto, o null si se ve una de las cuatro vistas. */
    var abierto by mutableStateOf<Long?>(null)
        private set

    var eleccion by mutableStateOf<Eleccion?>(null)
        private set

    fun ver(v: Vista) {
        vista = v
        abierto = null
        eleccion = null
    }

    fun abrir(id: Long) {
        abierto = id
        eleccion = null
    }

    fun cerrar() {
        abierto = null
    }

    fun elegir(lunes: LocalDate?) {
        eleccion = Eleccion(lunes)
    }

    fun cerrarEleccion() {
        eleccion = null
    }

    fun cambiar(cambio: (Cuaderno) -> Cuaderno) = almacen.cambiar(cambio)

    fun editar(id: Long, cambio: (Estudio) -> Estudio) = almacen.cambiar { it.cambiar(id, cambio) }
}
