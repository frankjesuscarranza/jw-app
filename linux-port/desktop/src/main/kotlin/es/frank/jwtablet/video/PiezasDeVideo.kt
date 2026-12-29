package es.frank.jwtablet.video

import java.io.File

/**
 * Lo que GStreamer necesita para los vídeos de jw.org (MP4 con H.264) va en paquetes sueltos
 * que no todas las distribuciones instalan. El motor no dice cuál falta: solo se queda
 * esperando. Así que se mira antes.
 */
internal object PiezasDeVideo {
    private val CARPETAS = listOf(
        "/usr/lib/gstreamer-1.0",
        "/usr/lib64/gstreamer-1.0",
        "/usr/lib/x86_64-linux-gnu/gstreamer-1.0",
        "/usr/lib/aarch64-linux-gnu/gstreamer-1.0",
    )
    /** Cada paquete y los archivos que valen, con que haya uno. */
    private val PIEZAS = listOf(
        "gst-plugins-good" to listOf("libgstisomp4.so"),
        "gst-libav" to listOf("libgstlibav.so", "libgstopenh264.so", "libgstva.so", "libgstnvcodec.so"),
    )

    fun queFalta(): String? {
        val variables = listOf("GST_PLUGIN_PATH", "GST_PLUGIN_PATH_1_0", "GST_PLUGIN_SYSTEM_PATH", "GST_PLUGIN_SYSTEM_PATH_1_0")
        return queFalta(CARPETAS + variables.flatMap { System.getenv(it).orEmpty().split(':') })
    }

    /** Si no se reconoce ninguna carpeta no se puede saber: null, y que lo intente el motor. */
    fun queFalta(carpetas: List<String>): String? {
        val hay = carpetas.filter(String::isNotBlank).map(::File).filter(File::isDirectory)
        if (hay.isEmpty()) return null
        val faltan = PIEZAS.filter { (_, archivos) -> hay.none { carpeta -> archivos.any { File(carpeta, it).exists() } } }
        return faltan.joinToString(" + ") { "«${it.first}»" }.ifEmpty { null }
    }
}
