package es.frank.jwtablet.data

import java.text.Normalizer
import java.util.Locale

/*
 * Lectura de las páginas de jw.org con información sobre los libros de la Biblia:
 * la «Tabla de los libros de la Biblia», la página que los agrupa («¿De qué tratan los
 * libros de la Biblia?») y la página «Información sobre…» de cada libro de la Biblia de
 * estudio. Portado del servidor (servidor/extra/server/utils/bibleInfoParser.ts) para que
 * el modo integrado produzca los mismos datos. Funciones puras, probables sin red.
 */

/** Una fila de la «Tabla de los libros de la Biblia». */
data class FilaDeLaTabla(
    val completed: String?,
    val name: String,
    val place: String?,
    val timeCovered: String?,
    val writer: String?,
)

/** Un grupo de libros («El pentateuco») con sus nombres y su frase resumen. */
data class GrupoDeLibros(val group: String, val names: List<String>, val summary: String)

object InfoLibros {

    private val ENTIDADES = mapOf(
        "&#39;" to "'",
        "&amp;" to "&",
        "&gt;" to ">",
        "&lt;" to "<",
        "&nbsp;" to " ",
        "&quot;" to "\"",
    )

    /** Quita las etiquetas y deja el texto limpio, con los espacios normalizados. */
    fun htmlToText(html: String): String = html
        .replace(Regex("<[^>]+>"), "")
        .replace(Regex("&(?:#39|amp|gt|lt|nbsp|quot);")) { ENTIDADES[it.value] ?: it.value }
        .replace(Regex("&#(\\d+);")) { String(Character.toChars(it.groupValues[1].toInt())) }
        .replace(Regex("\\s+"), " ")
        .trim()

    /** Para comparar nombres: minúsculas y sin tildes. */
    fun normalizeBookName(name: String): String = Normalizer.normalize(name, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}"), "")
        .lowercase()
        .replace(Regex("\\s+"), " ")
        .trim()

    /** «a.e.c.» → «a. e. c.», como lo escribe la propia Biblia en el texto corrido. */
    private fun spaceEra(text: String): String = text
        .replace(Regex("\\ba\\.\\s?e\\.\\s?c\\."), "a. e. c.")
        .replace(Regex("(^|[^.\\s])\\s?\\be\\.\\s?c\\.")) { "${it.groupValues[1]} e. c." }
        .trim()

    /** Añade la era a una fecha de la tabla si la columna la da por supuesta y acaba en año. */
    private fun withEra(cell: String?, era: String?): String? {
        if (cell == null) return null
        val text = spaceEra(cell)
        if (era != null && Regex("\\d$").containsMatchIn(text) && !Regex("\\be\\. c\\.").containsMatchIn(text)) {
            return "$text $era"
        }
        return text
    }

    /**
     * Lee las tablas de la «Tabla de los libros de la Biblia». Cada tabla dice en su
     * cabecera en qué era están sus fechas («CUÁNDO SE COMPLETÓ (a.e.c.)»); se añade a
     * cada fecha que acaba en un año para que se entienda sola.
     */
    fun parseTabla(html: String): List<FilaDeLaTabla> {
        val filas = ArrayList<FilaDeLaTabla>()
        for (tabla in Regex("<table[\\s\\S]*?</table>").findAll(html)) {
            val cabecera = htmlToText(Regex("<thead[\\s\\S]*?</thead>").find(tabla.value)?.value ?: "")
            fun eraDe(columna: Regex): String? {
                val m = columna.find(cabecera) ?: return null
                return when {
                    Regex("a\\.\\s?e\\.\\s?c\\.").containsMatchIn(m.value) -> "a. e. c."
                    Regex("e\\.\\s?c\\.").containsMatchIn(m.value) -> "e. c."
                    else -> null
                }
            }
            val eraCompletado = eraDe(Regex("COMPLET\\S*\\s*\\([^)]*\\)", RegexOption.IGNORE_CASE))
            val eraAbarcado = eraDe(Regex("ABARCADO\\s*\\([^)]*\\)", RegexOption.IGNORE_CASE))

            val cuerpo = tabla.value.replace(Regex("<thead[\\s\\S]*?</thead>"), "")
            for (fila in Regex("<tr[\\s\\S]*?</tr>").findAll(cuerpo)) {
                val celdas = Regex("<td[\\s\\S]*?</td>").findAll(fila.value)
                    .map { htmlToText(it.value).ifEmpty { null } }.toList()
                if (celdas.size < 5 || celdas[0] == null) continue
                filas.add(
                    FilaDeLaTabla(
                        completed = withEra(celdas.getOrNull(3), eraCompletado),
                        name = celdas[0]!!,
                        place = celdas.getOrNull(2),
                        timeCovered = withEra(celdas.getOrNull(4), eraAbarcado),
                        writer = celdas.getOrNull(1),
                    )
                )
            }
        }
        return filas
    }

    /**
     * Separa una lista de libros escrita en prosa: «1 y 2 Samuel, 1 y 2 Reyes, y 1 y 2
     * Crónicas» o «1, 2 y 3 Juan, y Judas».
     */
    fun splitNombres(lista: String): List<String> {
        val expandida = lista.replace(Regex("((?:\\d, )*\\d) y (\\d) ([^\\s,]+)")) { m ->
            (m.groupValues[1].split(", ") + m.groupValues[2]).joinToString(", ") { "$it ${m.groupValues[3]}" }
        }
        return expandida
            .split(",")
            .flatMap { it.replace(Regex("^\\s*y\\s+"), "").split(Regex("\\s+y\\s+")) }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    /** «EL PENTATEUCO (5 LIBROS):» → «El pentateuco». */
    private fun nombreDelGrupo(titulo: String): String {
        val texto = htmlToText(titulo)
            .replace(Regex("\\([^)]*\\)"), "")
            .replace(Regex(":\\s*$"), "")
            .trim()
            .lowercase(Locale("es"))
        return texto.replaceFirstChar { it.uppercase(Locale("es")) }
    }

    /**
     * Lee la página que agrupa los libros. Tras cada título de grupo (h3) vienen parejas
     * de párrafos: la lista de libros en negrita y la frase que los resume. Los grupos de
     * un solo libro («HECHOS DE LOS APÓSTOLES») no traen lista: el libro es el título.
     */
    fun parseGrupos(html: String): List<GrupoDeLibros> {
        val grupos = ArrayList<GrupoDeLibros>()
        var grupo: String? = null
        var nombres: List<String>? = null
        var resumenes = 0

        // Solo el cuerpo del artículo: antes va la cabecera de la página y después el pie.
        val inicio = html.indexOf("class=\"bodyTxt\"")
        val fin = html.indexOf("</article>", if (inicio < 0) 0 else inicio)
        val cuerpo = if (inicio < 0) "" else html.substring(inicio, if (fin < 0) html.length else fin)

        for (m in Regex("<(h3|p)\\b([^>]*)>([\\s\\S]*?)</\\1>").findAll(cuerpo)) {
            val (etiqueta, atributos, contenido) = Triple(m.groupValues[1], m.groupValues[2], m.groupValues[3])
            if (etiqueta == "h3") {
                grupo = nombreDelGrupo(contenido)
                nombres = null
                resumenes = 0
                continue
            }
            if (grupo == null || Regex("class=\"[^\"]*\\bse\\b").containsMatchIn(atributos)) continue
            val texto = htmlToText(contenido)
            if (texto.isEmpty()) continue
            if (Regex("^\\s*<strong>").containsMatchIn(contenido) &&
                Regex("</strong>\\s*$").containsMatchIn(contenido)
            ) {
                nombres = splitNombres(texto)
            } else if (nombres != null || resumenes == 0) {
                grupos.add(GrupoDeLibros(grupo, nombres ?: listOf(grupo), texto))
                nombres = null
                resumenes++
            }
        }
        return grupos
    }

    /**
     * Lee los «Datos interesantes» de la página «Información sobre…» de un libro: los
     * puntos de la lista que sigue a ese título. Muchos libros no los tienen.
     */
    fun parseDatos(html: String): List<String> {
        val inicio = Regex("<h2[^>]*>[^<]*(?:Datos interesantes|Interesting Facts)[^<]*</h2>", RegexOption.IGNORE_CASE)
            .find(html)?.range?.first ?: return emptyList()
        val lista = Regex("<ul[^>]*>([\\s\\S]*?)</ul>").find(html.substring(inicio))?.groupValues?.get(1) ?: ""
        return Regex("<li[\\s\\S]*?</li>").findAll(lista).map { htmlToText(it.value) }.filter { it.isNotEmpty() }.toList()
    }
}
