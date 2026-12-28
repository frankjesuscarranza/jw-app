package es.frank.jwtablet.plataforma

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.awt.Desktop
import java.awt.GraphicsEnvironment
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/**
 * Implementación de rutas para Windows siguiendo las carpetas estándar de usuario:
 * - Configuración: %APPDATA%\jw-app\ajustes.properties
 * - Datos:         %LOCALAPPDATA%\jw-app\data
 * - Caché:         %LOCALAPPDATA%\jw-app\cache
 */
class RutasWindows(
    nombreApp: String = "jw-app",
    homeUsuario: String = System.getProperty("user.home"),
    leerEntorno: (String) -> String? = System::getenv,
) : RutasPlataforma {

    private val roamingBase: File = resolverBase(
        valor = leerEntorno("APPDATA"),
        respaldo = File(File(homeUsuario, "AppData"), "Roaming"),
    )
    private val localBase: File = resolverBase(
        valor = leerEntorno("LOCALAPPDATA"),
        respaldo = File(File(homeUsuario, "AppData"), "Local"),
    )

    val carpetaConfig: File = File(roamingBase, nombreApp).apply { mkdirs() }
    override val carpetaDatos: File = File(File(localBase, nombreApp), "data").apply { mkdirs() }
    override val carpetaCache: File = File(File(localBase, nombreApp), "cache").apply { mkdirs() }
    override val carpetaAdicional: File? = null

    override fun espacioLibreBytes(ruta: File): Long = runCatching {
        val objetivo = generateSequence(ruta.absoluteFile) { it.parentFile }.first { it.exists() }
        Files.getFileStore(objetivo.toPath()).usableSpace
    }.getOrDefault(ruta.usableSpace)

    companion object {
        internal fun resolverBase(valor: String?, respaldo: File): File {
            val limpio = valor?.trim()?.takeIf { it.isNotEmpty() }
            return if (limpio != null) File(limpio) else respaldo
        }
    }
}

/** Preferencias persistidas en disco de forma atómica con notificación reactiva de idioma. */
class PreferenciasArchivoWindows(private val archivo: File) : Preferencias {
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
        temporal.outputStream().buffered().use { props.store(it, "JW App Windows Settings") }
        moverAtomico(temporal, archivo)
    }

    companion object {
        private const val SEPARADOR_CONJUNTO = '\u001F'

        fun moverAtomico(origen: File, destino: File) {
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

/** Integración con escritorio Windows vía java.awt.Desktop y fallback shell nativo. */
class IntegracionWindows(override val versionInstalada: String = "0.6.20") : IntegracionSistema {
    override val soportaCompartirNativo: Boolean = false

    override fun abrirPdf(archivo: File): Boolean {
        if (!archivo.isFile) return false
        if (Desktop.isDesktopSupported()) {
            val desktop = Desktop.getDesktop()
            if (desktop.isSupported(Desktop.Action.OPEN)) {
                if (runCatching { desktop.open(archivo) }.isSuccess) return true
            }
        }
        return runCatching {
            ProcessBuilder("cmd", "/c", "start", "", archivo.absolutePath).start()
            true
        }.getOrDefault(false)
    }

    override fun abrirEnlace(url: String): Boolean {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return false
        if (Desktop.isDesktopSupported()) {
            val desktop = Desktop.getDesktop()
            if (desktop.isSupported(Desktop.Action.BROWSE)) {
                if (runCatching { desktop.browse(URI(url)) }.isSuccess) return true
            }
        }
        return runCatching {
            ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start()
            true
        }.getOrDefault(false)
    }

    override fun copiarTexto(texto: String) {
        if (GraphicsEnvironment.isHeadless()) return
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(texto), null)
        }
    }

    override fun compartirTexto(texto: String) = copiarTexto(texto)
}

fun crearEntornoWindows(version: String = "0.6.20"): EntornoPlataforma {
    val rutas = RutasWindows()
    return EntornoPlataforma(
        rutas = rutas,
        preferencias = PreferenciasArchivoWindows(File(rutas.carpetaConfig, "ajustes.properties")),
        sistema = IntegracionWindows(version),
    )
}
