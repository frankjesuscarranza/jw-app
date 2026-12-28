package es.frank.jwtablet.data

import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.plataforma.RutasPlataforma
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** Dónde se guardan las descargas y cuánto ocupan, desacoplado de StatFs y Context. */
object Almacen {

    private const val CLAVE_EXTERNO = "descargas_externas"
    private const val CARPETA = "texto-diario"

    fun carpetaTextoDiario(entorno: EntornoPlataforma): File = File(base(entorno), CARPETA)

    fun adicional(rutas: RutasPlataforma): File? = rutas.carpetaAdicional

    fun enAdicional(entorno: EntornoPlataforma): Boolean =
        entorno.rutas.carpetaAdicional != null && entorno.preferencias.leerBooleano(CLAVE_EXTERNO, false)

    private fun base(entorno: EntornoPlataforma): File =
        if (enAdicional(entorno)) entorno.rutas.carpetaAdicional!! else entorno.rutas.carpetaDatos

    fun pesoTextoDiario(rutas: RutasPlataforma): Long =
        peso(File(rutas.carpetaDatos, CARPETA)) +
            (rutas.carpetaAdicional?.let { peso(File(it, CARPETA)) } ?: 0L)

    data class BibliaDescargada(val simbolo: String, val peso: Long, val completa: Boolean)

    fun bibliasDescargadas(rutas: RutasPlataforma): List<BibliaDescargada> =
        File(rutas.carpetaCache, "api2").listFiles().orEmpty()
            .filter { it.isDirectory && it.name.startsWith("biblia-") }
            .map { BibliaDescargada(it.name.removePrefix("biblia-"), peso(it), File(it, ".completa").isFile) }
            .filter { it.peso > 0 }
            .sortedBy { it.simbolo }

    suspend fun borrarBiblia(rutas: RutasPlataforma, simbolo: String): Unit = withContext(Dispatchers.IO) {
        File(File(rutas.carpetaCache, "api2"), "biblia-$simbolo").deleteRecursively()
    }

    fun libre(rutas: RutasPlataforma, ruta: File): Long = rutas.espacioLibreBytes(ruta)

    suspend fun mover(entorno: EntornoPlataforma, aAdicional: Boolean): String? = withContext(Dispatchers.IO) {
        runCatching {
            val externo = checkNotNull(entorno.rutas.carpetaAdicional)
            val origen = File(if (aAdicional) entorno.rutas.carpetaDatos else externo, CARPETA)
            val destino = File(if (aAdicional) externo else entorno.rutas.carpetaDatos, CARPETA)
            if (origen.isDirectory) {
                destino.mkdirs()
                origen.listFiles()?.forEach { archivo ->
                    archivo.copyTo(File(destino, archivo.name), overwrite = true)
                    archivo.delete()
                }
                origen.delete()
            }
            entorno.preferencias.guardarBooleano(CLAVE_EXTERNO, aAdicional)
            null
        }.getOrElse { T.noSeMovieron(it.message) }
    }

    private fun peso(carpeta: File): Long =
        carpeta.walkBottomUp().filter { it.isFile }.sumOf { it.length() }

    /** «1,2 MB», «34,5 GB»… en el idioma de la app. */
    fun humano(bytes: Long): String {
        val idioma = if (T.en) Locale.US else Locale.forLanguageTag("es")
        val kb = 1024.0
        return when {
            bytes >= kb * kb * kb -> String.format(idioma, "%.1f GB", bytes / (kb * kb * kb))
            bytes >= kb * kb -> String.format(idioma, "%.1f MB", bytes / (kb * kb))
            else -> String.format(idioma, "%.0f KB", bytes / kb)
        }
    }
}
