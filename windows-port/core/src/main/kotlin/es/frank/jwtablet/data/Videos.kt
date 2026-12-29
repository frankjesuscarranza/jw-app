package es.frank.jwtablet.data

import kotlinx.serialization.Serializable

/** Un vídeo de jw.org (ruta /api/v1/mediator/media-items): su título, su foto y sus archivos. */
@Serializable
data class VideoItem(
    val title: String = "",
    /** Su clave en jw.org («pub-jwb-115_7_VIDEO»). */
    val languageAgnosticNaturalKey: String = "",
    /** En segundos. */
    val duration: Double = 0.0,
    val images: Map<String, Map<String, String>> = emptyMap(),
    val files: List<VideoFile> = emptyList(),
) {
    /** La foto del vídeo en apaisado, o vacía si no la hay. */
    val miniatura: String
        get() = FOTOS.firstNotNullOfOrNull { (forma, medida) -> images[forma]?.get(medida) }.orEmpty()

    /** «6:06», o «1:02:30» si pasa de una hora. */
    val tiempo: String get() = reloj((duration * 1000).toLong())

    /** El MP4 de mejor calidad que no pasa de [altoMaximo] líneas; si todos pasan, el menor. */
    fun archivo(altoMaximo: Int = 720): String? {
        val validos = files.filter { it.alto > 0 && it.progressiveDownloadURL.endsWith(".mp4") }
        return (validos.filter { it.alto <= altoMaximo }.maxByOrNull { it.alto } ?: validos.minByOrNull { it.alto })
            ?.progressiveDownloadURL
    }

    companion object {
        private val FOTOS = listOf("wss" to "lg", "lsr" to "xl", "lss" to "lg", "wss" to "sm", "sqr" to "lg")

        /** Un tiempo en milisegundos como lo enseña un reproductor. */
        fun reloj(milisegundos: Long): String {
            val total = (milisegundos.coerceAtLeast(0) + 500) / 1000
            val segundos = (total % 60).toString().padStart(2, '0')
            val minutos = total / 60 % 60
            val horas = total / 3600
            return if (horas > 0) "$horas:${minutos.toString().padStart(2, '0')}:$segundos" else "$minutos:$segundos"
        }
    }
}

@Serializable
data class VideoFile(
    /** «720p». */
    val label: String = "",
    val progressiveDownloadURL: String = "",
) {
    val alto: Int get() = label.removeSuffix("p").toIntOrNull() ?: 0
}
