package es.frank.jwtablet.estudio

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.time.LocalDateTime

/**
 * Los estudios, guardados en un archivo del propio dispositivo: no pasan por ningún servidor.
 * Hay uno solo para toda la app, así no se pierde lo último escrito al recrear la pantalla.
 */
class AlmacenEstudios internal constructor(private val archivo: File, alcance: CoroutineScope) {

    private val _cuaderno = MutableStateFlow(leer())
    val cuaderno: StateFlow<Cuaderno> = _cuaderno.asStateFlow()

    private val _error = MutableStateFlow(false)

    /** Si el último guardado falló (por ejemplo, sin espacio). */
    val error: StateFlow<Boolean> = _error.asStateFlow()

    // Solo interesa el último estado: si se escribe deprisa, los intermedios se saltan.
    private val pendientes = Channel<Cuaderno>(Channel.CONFLATED)

    init {
        alcance.launch { for (c in pendientes) _error.value = runCatching { escribir(c) }.isFailure }
    }

    fun cambiar(cambio: (Cuaderno) -> Cuaderno) {
        _cuaderno.update(cambio)
        pendientes.trySend(_cuaderno.value)
    }

    private fun leer(): Cuaderno {
        if (!archivo.isFile) return Cuaderno()
        return runCatching { JSON.decodeFromString<Cuaderno>(archivo.readText()) }.getOrElse {
            // Ilegible: se aparta en vez de pisarlo, por si se puede recuperar.
            archivo.copyTo(File(archivo.path + ".ilegible"), overwrite = true)
            Cuaderno()
        }
    }

    /** Se escribe aparte y se renombra: nunca queda un archivo a medias. */
    private fun escribir(c: Cuaderno) {
        archivo.parentFile?.mkdirs()
        val temporal = File(archivo.path + ".tmp")
        temporal.writeText(JSON.encodeToString(Cuaderno.serializer(), c))
        if (!temporal.renameTo(archivo)) throw IOException("No se pudo guardar ${archivo.name}")
    }

    companion object {
        private fun crear(app: Context): AlmacenEstudios {
            val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            val almacen = AlmacenEstudios(File(app.filesDir, "estudios.json"), alcance)
            // Cualquier cambio (terminar, mover, poner tema…) puede cambiar el próximo aviso.
            alcance.launch {
                almacen.cuaderno.map { it.proximoAviso(LocalDateTime.now()) }.distinctUntilChanged()
                    .collect { Avisador.programar(app, it) }
            }
            return almacen
        }

        private val JSON = Json { ignoreUnknownKeys = true }

        @Volatile
        private var instancia: AlmacenEstudios? = null

        fun get(context: Context): AlmacenEstudios = instancia ?: synchronized(this) {
            instancia ?: crear(context.applicationContext).also { instancia = it }
        }
    }
}
