package es.frank.jwtablet.integracion

import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.DescargadorBiblia
import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.plataforma.IntegracionLinux
import es.frank.jwtablet.plataforma.PreferenciasArchivoLinux
import es.frank.jwtablet.plataforma.RutasLinux
import java.io.File

/** Una instalación recién hecha de la app, con sus carpetas en [raiz]. */
class EntornoDePrueba(raiz: File) {
    private val rutas = RutasLinux(homeUsuario = raiz.absolutePath, leerEntorno = { null })
    private val ajustes = File(rutas.carpetaConfig, "ajustes.properties")

    init {
        PreferenciasArchivoLinux(ajustes).guardarBooleano("cache_migrada_v1", true)
    }

    private var entorno = leerDelDisco()

    val api: Api = arrancar()

    /** Otra vez desde cero en memoria, con lo que haya quedado en disco. */
    fun arrancar(): Api {
        entorno = leerDelDisco()
        Api::class.java.getDeclaredField("instancia").apply { isAccessible = true }.set(null, null)
        return Api.get(entorno)
    }

    private fun leerDelDisco() = EntornoPlataforma(rutas, PreferenciasArchivoLinux(ajustes), IntegracionLinux())

    fun descargarBiblia(simbolo: String) = DescargadorBiblia.descargar(entorno, simbolo)

    fun bibliaCompleta(simbolo: String): Boolean = DescargadorBiblia.marcaCompleta(rutas, simbolo).isFile
}
