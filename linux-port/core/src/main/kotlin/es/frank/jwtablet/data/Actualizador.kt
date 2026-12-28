package es.frank.jwtablet.data

import es.frank.jwtablet.plataforma.EntornoPlataforma
import es.frank.jwtablet.ui.T
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Comprueba en GitHub Releases si existe una versión más nueva que la instalada.
 * En escritorio Linux nunca autoinstala paquetes del sistema sin privilegios:
 * localiza el asset de Linux (.AppImage / .deb) o la página oficial de la release
 * y la abre en el navegador mediante xdg-open.
 */
object Actualizador {

    data class Estado(
        val comprobando: Boolean = false,
        val nueva: String = "",
        val url: String = "",
        val alDia: Boolean = false,
        val error: String? = null,
    )

    private val _estado = MutableStateFlow(Estado())
    val estado = _estado.asStateFlow()
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private const val ULTIMA_RELEASE =
        "https://api.github.com/repos/frankjesuscarranza/jw-app/releases/latest"
    private const val CADA_CUANTO = 6 * 60 * 60 * 1000L

    fun comprobar(entorno: EntornoPlataforma, aMano: Boolean = false) {
        val api = Api.get(entorno)
        if (!aMano) {
            val hace = System.currentTimeMillis() - entorno.preferencias.leerEnteroLargo("actualizador_visto", 0)
            if (hace < CADA_CUANTO || _estado.value.comprobando || _estado.value.nueva.isNotEmpty()) {
                // Dentro de la tregua no se vuelve a preguntar a GitHub, pero la última
                // respuesta guardada sirve para que el aviso de arranque salga igual.
                if (_estado.value.nueva.isEmpty() && !_estado.value.comprobando) {
                    val nueva = entorno.preferencias.leerTexto("actualizador_nueva").orEmpty()
                    val url = entorno.preferencias.leerTexto("actualizador_url").orEmpty()
                    if (nueva.isNotEmpty() && url.isNotEmpty() && esMasNueva(nueva, entorno.sistema.versionInstalada)) {
                        _estado.update { it.copy(nueva = nueva, url = url) }
                    }
                }
                return
            }
        }
        _estado.update { it.copy(comprobando = true, alDia = false, error = null) }
        alcance.launch {
            val r = api.get(ULTIMA_RELEASE)
            if (!r.ok) {
                _estado.update { it.copy(comprobando = false, error = r.error ?: T.errorN(r.code, "GitHub")) }
                return@launch
            }
            entorno.preferencias.guardarEnteroLargo("actualizador_visto", System.currentTimeMillis())
            runCatching {
                val release = api.json.parseToJsonElement(r.body).jsonObject
                val version = release["tag_name"]!!.jsonPrimitive.content.removePrefix("v")
                val paginaRelease = release["html_url"]?.jsonPrimitive?.content.orEmpty()
                val assetLinux = release["assets"]?.jsonArray?.map { it.jsonObject }
                    ?.firstOrNull { asset ->
                        val nombre = asset["name"]?.jsonPrimitive?.content?.lowercase().orEmpty()
                        nombre.endsWith(".appimage") || nombre.endsWith(".deb") || nombre.endsWith(".flatpak")
                    }
                val url = assetLinux?.get("browser_download_url")?.jsonPrimitive?.content
                    ?.takeIf { it.isNotEmpty() } ?: paginaRelease
                val instalada = entorno.sistema.versionInstalada
                if (esMasNueva(version, instalada) && url.isNotEmpty()) {
                    entorno.preferencias.guardarTexto("actualizador_nueva", version)
                    entorno.preferencias.guardarTexto("actualizador_url", url)
                    _estado.update { it.copy(comprobando = false, nueva = version, url = url) }
                } else {
                    entorno.preferencias.guardarTexto("actualizador_nueva", null)
                    entorno.preferencias.guardarTexto("actualizador_url", null)
                    _estado.update { it.copy(comprobando = false, alDia = true) }
                }
            }.getOrElse { e ->
                _estado.update { it.copy(comprobando = false, error = e.message ?: T.respuestaInesperada(null)) }
            }
        }
    }

    /** «0.6.11» es más nueva que «0.6.9»: se compara número a número, no como texto. */
    internal fun esMasNueva(version: String, instalada: String): Boolean {
        val a = version.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val b = instalada.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val d = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
            if (d != 0) return d > 0
        }
        return false
    }

    /** Abre la descarga o página de la nueva release en el navegador del escritorio Linux. */
    fun abrirDescarga(entorno: EntornoPlataforma): Boolean {
        val url = _estado.value.url.takeIf { it.isNotEmpty() } ?: return false
        return entorno.sistema.abrirEnlace(url)
    }
}
