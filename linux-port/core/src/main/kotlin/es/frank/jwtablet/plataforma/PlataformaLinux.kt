package es.frank.jwtablet.plataforma

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.awt.GraphicsEnvironment
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/**
 * Implementación de rutas para Linux siguiendo XDG Base Directory Specification:
 * - Configuración: $XDG_CONFIG_HOME/jw-app (~/.config/jw-app)
 * - Datos:         $XDG_DATA_HOME/jw-app   (~/.local/share/jw-app)
 * - Caché:         $XDG_CACHE_HOME/jw-app  (~/.cache/jw-app)
 */
class RutasLinux(
    nombreApp: String = "jw-app",
    homeUsuario: String = System.getProperty("user.home"),
    leerEntorno: (String) -> String? = System::getenv,
) : RutasPlataforma {

    val carpetaConfig: File = resolverXdg(leerEntorno("XDG_CONFIG_HOME"), "$homeUsuario/.config", nombreApp)
    override val carpetaDatos: File = resolverXdg(leerEntorno("XDG_DATA_HOME"), "$homeUsuario/.local/share", nombreApp)
    override val carpetaCache: File = resolverXdg(leerEntorno("XDG_CACHE_HOME"), "$homeUsuario/.cache", nombreApp)
    override val carpetaAdicional: File? = null

    override fun espacioLibreBytes(ruta: File): Long = runCatching {
        val objetivo = generateSequence(ruta.absoluteFile) { it.parentFile }.first { it.exists() }
        Files.getFileStore(objetivo.toPath()).usableSpace
    }.getOrDefault(ruta.usableSpace)

    companion object {
        internal fun resolverXdg(valorXdg: String?, respaldoAbsoluto: String, nombreApp: String): File {
            // La especificación XDG exige ignorar rutas relativas en variables XDG_*.
            val base = valorXdg?.trim()?.takeIf { it.startsWith("/") } ?: respaldoAbsoluto
            return File(base, nombreApp).apply { mkdirs() }
        }
    }
}

/** Preferencias persistidas en disco de forma atómica con notificación reactiva de idioma. */
class PreferenciasArchivoLinux(private val archivo: File) : Preferencias {
    private val candado = Any()
    private val props = Properties().apply {
        if (archivo.isFile) {
            runCatching { archivo.inputStream().buffered().use(::load) }
        }
    }
    private val _idioma = MutableStateFlow(props.getProperty("idioma_simbolo", "es") ?: "es")
    override val idiomaObservado: StateFlow<String> = _idioma.asStateFlow()

    override fun leerTexto(clave: String, porDefecto: String?): String? =
        synchronized(candado) { props.getProperty(clave) ?: porDefecto }

    override fun guardarTexto(clave: String, valor: String?) {
        val nuevoIdioma = synchronized(candado) {
            if (valor == null) props.remove(clave) else props.setProperty(clave, valor)
            persistirAtomico()
            if (clave == "idioma_simbolo") (valor ?: "es") else null
        }
        if (nuevoIdioma != null) _idioma.value = nuevoIdioma
    }

    override fun leerBooleano(clave: String, porDefecto: Boolean): Boolean =
        leerTexto(clave)?.toBooleanStrictOrNull() ?: porDefecto

    override fun guardarBooleano(clave: String, valor: Boolean) =
        guardarTexto(clave, valor.toString())

    override fun leerEnteroLargo(clave: String, porDefecto: Long): Long =
        leerTexto(clave)?.toLongOrNull() ?: porDefecto

    override fun guardarEnteroLargo(clave: String, valor: Long) =
        guardarTexto(clave, valor.toString())

    override fun leerFlotante(clave: String, porDefecto: Float): Float =
        leerTexto(clave)?.toFloatOrNull() ?: porDefecto

    override fun guardarFlotante(clave: String, valor: Float) =
        guardarTexto(clave, valor.toString())

    override fun leerConjunto(clave: String): Set<String> =
        leerTexto(clave)?.takeIf { it.isNotEmpty() }?.split(SEPARADOR_CONJUNTO)?.toSet().orEmpty()

    override fun guardarConjunto(clave: String, valores: Set<String>) =
        guardarTexto(clave, valores.joinToString(SEPARADOR_CONJUNTO.toString()))

    private fun persistirAtomico() {
        val padre = archivo.parentFile?.apply { mkdirs() }
        val temporal = File(padre, "${archivo.name}.tmp")
        temporal.outputStream().buffered().use { props.store(it, "JW App Linux Settings") }
        moverAtomico(temporal, archivo)
    }

    companion object {
        private const val SEPARADOR_CONJUNTO = '\u001F'

        internal fun moverAtomico(origen: File, destino: File) {
            destino.parentFile?.mkdirs()
            runCatching {
                Files.move(
                    origen.toPath(),
                    destino.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            }.onFailure {
                Files.move(origen.toPath(), destino.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        }
    }
}

/** Integración con escritorios Linux (Wayland/X11/Flatpak vía xdg-open y portapapeles AWT). */
class IntegracionLinux(override val versionInstalada: String = "0.6.20") : IntegracionSistema {
    override val soportaCompartirNativo: Boolean = false

    override fun abrirPdf(archivo: File): Boolean =
        archivo.isFile && lanzarXdgOpen(archivo.absolutePath)

    override fun abrirEnlace(url: String): Boolean =
        (url.startsWith("https://") || url.startsWith("http://")) && lanzarXdgOpen(url)

    override fun copiarTexto(texto: String) {
        if (GraphicsEnvironment.isHeadless()) return
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(texto), null)
        }
    }

    override fun compartirTexto(texto: String) = copiarTexto(texto)

    private fun lanzarXdgOpen(argumento: String): Boolean = runCatching {
        ProcessBuilder("xdg-open", argumento)
            .redirectErrorStream(true)
            .start()
        true
    }.getOrDefault(false)
}

fun crearEntornoLinux(version: String = "0.6.20"): EntornoPlataforma {
    val rutas = RutasLinux()
    return EntornoPlataforma(
        rutas = rutas,
        preferencias = PreferenciasArchivoLinux(File(rutas.carpetaConfig, "ajustes.properties")),
        sistema = IntegracionLinux(version),
    )
}
