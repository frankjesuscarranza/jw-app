package es.frank.jwtablet.data

import android.content.Context
import android.os.StatFs
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** Dónde se guardan las descargas y cuánto ocupan: lo que enseña Ajustes → Descargas. */
object Almacen {

    private const val CLAVE_EXTERNO = "descargas_externas"
    private const val CARPETA = "texto-diario"

    /** Carpeta del texto diario según la preferencia (interna o almacenamiento adicional). */
    fun carpetaTextoDiario(context: Context): File = File(base(context), CARPETA)

    /** El almacenamiento adicional (tarjeta SD o USB), si lo hay. */
    fun adicional(context: Context): File? =
        context.getExternalFilesDirs(null).drop(1).firstOrNull { it != null }

    /** Si las descargas están (y pueden seguir) en el almacenamiento adicional. */
    fun enAdicional(context: Context): Boolean =
        adicional(context) != null && Api.get(context).prefs.getBoolean(CLAVE_EXTERNO, false)

    private fun base(context: Context): File =
        if (enAdicional(context)) adicional(context)!! else context.filesDir

    /** Lo que ocupa el texto diario guardado (esté donde esté). */
    fun pesoTextoDiario(context: Context): Long =
        peso(File(context.filesDir, CARPETA)) +
            (adicional(context)?.let { peso(File(it, CARPETA)) } ?: 0L)

    /** Lo que ocupa la Biblia guardada en la tablet (los capítulos y datos ya leídos). */
    /** Una Biblia descargada: su idioma, lo que ocupa y si está entera. */
    data class BibliaDescargada(val simbolo: String, val peso: Long, val completa: Boolean)

    /** Idiomas de la Biblia con contenido descargado. */
    fun bibliasDescargadas(context: Context): List<BibliaDescargada> =
        File(context.cacheDir, "api2").listFiles().orEmpty()
            .filter { it.isDirectory && it.name.startsWith("biblia-") }
            .map { BibliaDescargada(it.name.removePrefix("biblia-"), peso(it), File(it, ".completa").isFile) }
            .filter { it.peso > 0 }
            .sortedBy { it.simbolo }

    /** Borra la Biblia guardada; lo leído se volverá a pedir al servidor. */
    /** Borra la Biblia descargada de un idioma. */
    suspend fun borrarBiblia(context: Context, simbolo: String): Unit = withContext(Dispatchers.IO) {
        File(File(context.cacheDir, "api2"), "biblia-$simbolo").deleteRecursively()
    }

    /** Espacio libre que queda donde se guardan las descargas. */
    fun libre(ruta: File): Long = StatFs(ruta.path).availableBytes

    /**
     * Mueve las descargas al almacenamiento adicional (o de vuelta al interno) y deja
     * apuntada la elección. Devuelve el motivo si algo falló; null si todo fue bien.
     */
    suspend fun mover(context: Context, aAdicional: Boolean): String? = withContext(Dispatchers.IO) {
        runCatching {
            val externo = checkNotNull(adicional(context))
            val origen = File(if (aAdicional) context.filesDir else externo, CARPETA)
            val destino = File(if (aAdicional) externo else context.filesDir, CARPETA)
            if (origen.isDirectory) {
                destino.mkdirs()
                origen.listFiles()?.forEach { archivo ->
                    archivo.copyTo(File(destino, archivo.name), overwrite = true)
                    archivo.delete()
                }
                origen.delete()
            }
            Api.get(context).prefs.edit().putBoolean(CLAVE_EXTERNO, aAdicional).apply()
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
