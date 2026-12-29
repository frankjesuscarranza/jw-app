package es.frank.jwtablet.data

import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Un tramo de texto que es una cita bíblica escrita («Eze 9:4», «1 Cor. 6:18»). */
data class CitaEnTexto(
    val inicio: Int,
    val fin: Int,
    val libro: Int,
    val capitulo: Int,
    val versiculo: Int,
)

/**
 * Detector de citas bíblicas en texto plano, para publicaciones que no traen
 * las citas ya enlazadas (el programa de reuniones, los extractos de citas…).
 * El patrón se construye con los nombres y abreviaturas reales de los libros
 * del idioma (los de `/bible/{símbolo}/books`), así que vale para cualquier
 * idioma sin mapas a mano, y la cita encontrada se interpreta con el mismo
 * `parseCita` del texto diario.
 */
object CitasEnTexto {

    /** El índice de libros del idioma actual, por la ruta ya cacheada (30 días). */
    suspend fun indice(api: Api): Map<String, Pair<Int, Int>> {
        val r = api.getCached("/api/v1/bible/${api.simbolo}/books", 30 * Api.DIA)
        if (!r.ok) return emptyMap()
        val data = runCatching {
            api.json.parseToJsonElement(r.body).jsonObject["data"]?.jsonObject
        }.getOrNull() ?: return emptyMap()
        val libros = data.entries.mapNotNull { (numero, libro) ->
            val b = libro.jsonObject
            fun campo(nombre: String) = b[nombre]?.jsonPrimitive?.content.orEmpty()
            LibroParaCitas(
                chapters = campo("chapterCount").toIntOrNull() ?: return@mapNotNull null,
                names = listOf(
                    campo("standardAbbreviation"),
                    campo("officialAbbreviation"),
                    campo("standardName"),
                    campo("standardSingularBookName"),
                    campo("standardSingularAbbreviation"),
                    campo("standardPluralBookName"),
                    campo("standardPluralAbbreviation"),
                ),
                number = numero.toIntOrNull() ?: return@mapNotNull null,
            )
        }
        return TextoDiarioEpub.indiceDeLibros(libros)
    }

    /** Las citas bíblicas encontradas en un texto, en orden de aparición. */
    fun detectar(texto: String, indice: Map<String, Pair<Int, Int>>): List<CitaEnTexto> {
        if (indice.isEmpty() || texto.length < 4) return emptyList()
        synchronized(detectadas) {
            if (indiceDetectado !== indice) {
                detectadas.clear()
                indiceDetectado = indice
            }
            detectadas[texto]?.let { return it }
        }
        val citas = regexPara(indice).findAll(texto).mapNotNull { m ->
            val cita = TextoDiarioEpub.parseCita(m.value, indice) ?: return@mapNotNull null
            CitaEnTexto(m.range.first, m.range.last + 1, cita.book, cita.chapter, cita.verse)
        }.toList()
        synchronized(detectadas) { if (indiceDetectado === indice) detectadas[texto] = citas }
        return citas
    }

    // Lo ya detectado, por párrafo: el patrón lleva los nombres de los 66 libros y repasarlo
    // al volver a una pantalla costaba fotogramas. Reuniones lo deja hecho en segundo plano.
    private var indiceDetectado: Map<String, Pair<Int, Int>>? = null
    private val detectadas = object : LinkedHashMap<String, List<CitaEnTexto>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<CitaEnTexto>>) = size > 400
    }

    // El patrón ya construido para un índice: compilarlo es caro y el índice no cambia.
    @Volatile private var compilada: Pair<Map<String, Pair<Int, Int>>, Regex>? = null

    private fun regexPara(indice: Map<String, Pair<Int, Int>>): Regex {
        compilada?.let { if (it.first === indice) return it.second }
        // Nombres largos primero, para que «1 corintios» gane a «corintios» en la alternancia.
        // Las claves vienen normalizadas (minúscula y sin puntos): el patrón admite un punto
        // opcional tras cada palabra y no distingue mayúsculas, para casar «HECH. 17:11».
        val nombres = indice.keys.sortedByDescending { it.length }.joinToString("|") { clave ->
            clave.split(' ').joinToString("\\.?\\s") { Regex.escape(it) }
        }
        val regex = Regex(
            "(?<![\\p{L}\\d])(?:$nombres)\\.?\\s\\d{1,3}(?::\\d{1,3})?(?:\\s?[-–—,]\\s?\\d{1,3}(?::\\d{1,3})?)*",
            RegexOption.IGNORE_CASE,
        )
        compilada = indice to regex
        return regex
    }
}
