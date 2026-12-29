package es.frank.jwtablet.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import es.frank.jwtablet.ui.T
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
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
 * Busca la última versión publicada en las releases de GitHub y, si es más
 * nueva que la instalada, descarga su APK y abre el instalador del sistema
 * (Android pide una vez el permiso de instalar desde esta app). Al abrir
 * Ajustes se comprueba solo, como mucho una vez cada seis horas; el botón de
 * la tarjeta lo hace al momento. Vive fuera de las pantallas, como las
 * descargas: cambiar de pestaña no corta nada.
 */
object Actualizador {

    data class Estado(
        val comprobando: Boolean = false,
        val descargando: Boolean = false,
        /** La versión nueva («0.6.11»), vacía si no hay o aún no se sabe. */
        val nueva: String = "",
        val url: String = "",
        /** Comprobado hace nada y sin novedad. */
        val alDia: Boolean = false,
        val error: String? = null,
    )

    private val _estado = MutableStateFlow(Estado())
    val estado = _estado.asStateFlow()
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private const val ULTIMA_RELEASE =
        "https://api.github.com/repos/frankjesuscarranza/jw-app/releases/latest"
    private const val CADA_CUANTO = 6 * 60 * 60 * 1000L

    fun comprobar(context: Context, aMano: Boolean = false) {
        val app = context.applicationContext
        // Todo en el alcance propio: la parte «síncrona» también lee preferencias y
        // pregunta al sistema por la versión instalada, y se llama en cada arranque.
        alcance.launch {
            val api = Api.get(app)
            if (!aMano) {
                val hace = System.currentTimeMillis() - api.prefs.getLong("actualizador_visto", 0)
                if (hace < CADA_CUANTO || _estado.value.comprobando || _estado.value.nueva.isNotEmpty()) {
                    // Dentro de la tregua no se vuelve a preguntar a GitHub, pero la última
                    // respuesta guardada sirve para que el aviso de arranque salga igual.
                    if (_estado.value.nueva.isEmpty() && !_estado.value.comprobando) {
                        val nueva = api.prefs.getString("actualizador_nueva", "").orEmpty()
                        val url = api.prefs.getString("actualizador_url", "").orEmpty()
                        val instalada = app.packageManager
                            .getPackageInfo(app.packageName, 0).versionName.orEmpty()
                        if (nueva.isNotEmpty() && url.isNotEmpty() && esMasNueva(nueva, instalada)) {
                            _estado.update { it.copy(nueva = nueva, url = url) }
                        }
                    }
                    return@launch
                }
            }
            _estado.update { it.copy(comprobando = true, alDia = false, error = null) }
            val r = api.get(ULTIMA_RELEASE)
            if (!r.ok) {
                _estado.update { it.copy(comprobando = false, error = r.error ?: T.errorN(r.code, "GitHub")) }
                return@launch
            }
            api.prefs.edit().putLong("actualizador_visto", System.currentTimeMillis()).apply()
            runCatching {
                val release = api.json.parseToJsonElement(r.body).jsonObject
                val version = release["tag_name"]!!.jsonPrimitive.content.removePrefix("v")
                val apk = release["assets"]?.jsonArray?.map { it.jsonObject }
                    ?.firstOrNull { it["name"]?.jsonPrimitive?.content?.endsWith(".apk") == true }
                val url = apk?.get("browser_download_url")?.jsonPrimitive?.content.orEmpty()
                val instalada = app.packageManager
                    .getPackageInfo(app.packageName, 0).versionName.orEmpty()
                if (esMasNueva(version, instalada) && url.isNotEmpty()) {
                    api.prefs.edit()
                        .putString("actualizador_nueva", version)
                        .putString("actualizador_url", url)
                        .apply()
                    _estado.update { it.copy(comprobando = false, nueva = version, url = url) }
                } else {
                    api.prefs.edit()
                        .remove("actualizador_nueva")
                        .remove("actualizador_url")
                        .apply()
                    _estado.update { it.copy(comprobando = false, alDia = true) }
                }
            }.getOrElse { e ->
                _estado.update { it.copy(comprobando = false, error = e.message ?: T.respuestaInesperada(null)) }
            }
        }
    }

    /** «0.6.11» es más nueva que «0.6.9»: se compara número a número, no como texto. */
    internal fun esMasNueva(version: String, instalada: String): Boolean {
        val a = version.split(".").map { it.toIntOrNull() ?: 0 }
        val b = instalada.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val d = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
            if (d != 0) return d > 0
        }
        return false
    }

    /** Baja el APK a la caché y abre el instalador del sistema con él. */
    fun descargarEInstalar(context: Context) {
        val ahora = _estado.value
        if (ahora.url.isEmpty() || ahora.descargando) return
        val app = context.applicationContext
        _estado.update { it.copy(descargando = true, error = null) }
        alcance.launch {
            runCatching {
                val carpeta = File(app.cacheDir, "actualizaciones").apply { mkdirs() }
                // Fuera los APK de versiones anteriores: se acumulaban en la caché.
                carpeta.listFiles()?.forEach { it.delete() }
                val destino = File(carpeta, "jw-app-${ahora.nueva}.apk")
                val temporal = File(carpeta, "${destino.name}.tmp")
                val conexion = (URL(ahora.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 120_000
                    instanceFollowRedirects = true
                }
                try {
                    val codigo = conexion.responseCode
                    if (codigo !in 200..299) {
                        conexion.errorStream?.close()
                        throw IllegalStateException(T.errorN(codigo, "GitHub"))
                    }
                    // Primero a un temporal: si la descarga se corta, no queda un APK
                    // truncado con nombre bueno que el instalador intentaría abrir.
                    conexion.inputStream.use { entrada ->
                        temporal.outputStream().use { salida -> entrada.copyTo(salida) }
                    }
                } finally {
                    conexion.disconnect()
                }
                if (!temporal.renameTo(destino)) throw IllegalStateException(T.respuestaInesperada(null))
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.archivos", destino)
                app.startActivity(
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
                _estado.update { it.copy(descargando = false) }
            }.getOrElse { e ->
                _estado.update { it.copy(descargando = false, error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }
}
