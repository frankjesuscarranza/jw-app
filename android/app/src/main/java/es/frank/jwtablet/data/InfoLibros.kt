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

    // Regex compilados una sola vez: htmlToText corre por cada celda de las tablas.
    private val ETIQUETAS = Regex("<[^>]+>")
    private val ENTIDAD_CON_NOMBRE = Regex("&(?:#39|amp|gt|lt|nbsp|quot);")
    private val ENTIDAD_NUMERICA = Regex("&#(\\d+);")
    private val ESPACIOS = Regex("\\s+")
    private val DIACRITICOS = Regex("\\p{Mn}")
    private val AEC = Regex("\\ba\\.\\s?e\\.\\s?c\\.")
    private val EC_SUELTA = Regex("(^|[^.\\s])\\s?\\be\\.\\s?c\\.")
    private val CIFRA_Y_DUDA = Regex("(\\d)( \\(\\?\\))?$")
    private val ERA = Regex("a\\. e\\. c\\.|e\\. c\\.|B\\.C\\.E\\.|C\\.E\\.|a\\. n\\. e\\.|n\\. e\\.")
    private val TABLA = Regex("<table[\\s\\S]*?</table>")
    private val CABECERA_TABLA = Regex("<thead[\\s\\S]*?</thead>")
    private val CELDA_DE_CABECERA = Regex("<t[hd]\\b[\\s\\S]*?</t[hd]>")
    private val FILA = Regex("<tr[\\s\\S]*?</tr>")
    private val CELDA = Regex("<td[\\s\\S]*?</td>")
    private val NUMEROS_CON_Y = Regex("((?:\\d, )*\\d),? (?:y|i|and) (\\d) ([^\\s,]+)")
    private val Y_INICIAL = Regex("^\\s*(?:y|i|and)\\s+")
    private val Y_ENTRE_NOMBRES = Regex("\\s+(?:y|i|and)\\s+")
    private val PARENTESIS = Regex("\\([^)]*\\)")
    private val DOS_PUNTOS_FINALES = Regex(":\\s*$")
    private val TITULO_O_PARRAFO = Regex("<(h3|p)\\b([^>]*)>([\\s\\S]*?)</\\1>")
    private val CLASE_SE = Regex("class=\"[^\"]*\\bse\\b")
    private val EMPIEZA_EN_NEGRITA = Regex("^\\s*<strong>")
    private val ACABA_EN_NEGRITA = Regex("</strong>\\s*$")
    // En catalán no hay: jw.org no tiene la Biblia de estudio en ese idioma.
    private val TITULO_DATOS = Regex("<h2[^>]*>[^<]*(?:Datos interesantes|Noteworthy Facts)[^<]*</h2>", RegexOption.IGNORE_CASE)
    private val LISTA = Regex("<ul[^>]*>([\\s\\S]*?)</ul>")
    private val PUNTO_DE_LISTA = Regex("<li[\\s\\S]*?</li>")

    /** Quita las etiquetas y deja el texto limpio, con los espacios normalizados. */
    fun htmlToText(html: String): String = html
        .replace(ETIQUETAS, "")
        .replace(ENTIDAD_CON_NOMBRE) { ENTIDADES[it.value] ?: it.value }
        .replace(ENTIDAD_NUMERICA) { String(Character.toChars(it.groupValues[1].toInt())) }
        .replace(ESPACIOS, " ")
        .trim()

    /** Para comparar nombres: minúsculas y sin tildes. */
    fun normalizeBookName(name: String): String = Normalizer.normalize(name, Normalizer.Form.NFD)
        .replace(DIACRITICOS, "")
        .lowercase()
        .replace(ESPACIOS, " ")
        .trim()

    /** «a.e.c.» → «a. e. c.», como lo escribe la propia Biblia en el texto corrido. */
    private fun spaceEra(text: String): String = text
        .replace(AEC, "a. e. c.")
        .replace(EC_SUELTA) { "${it.groupValues[1]} e. c." }
        .trim()

    /**
     * Añade la era a una fecha de la tabla si la columna la da por supuesta y acaba en año,
     * con o sin duda: «c. 820 (?)» → «c. 820 a. e. c. (?)».
     */
    private fun withEra(cell: String?, era: String?): String? {
        if (cell == null) return null
        val text = spaceEra(cell)
        if (era == null || ERA.containsMatchIn(text)) return text
        return text.replace(CIFRA_Y_DUDA) { "${it.groupValues[1]} $era${it.groupValues[2]}" }
    }

    /**
     * Lee las tablas de la «Tabla de los libros de la Biblia». Cada tabla dice en su
     * cabecera en qué era están sus fechas («CUÁNDO SE COMPLETÓ (a.e.c.)»); se añade a
     * cada fecha que acaba en un año para que se entienda sola. Las columnas van en el mismo
     * orden en todos los idiomas: libro, escritor, lugar, cuándo se completó y qué abarca.
     */
    fun parseTabla(html: String): List<FilaDeLaTabla> {
        val filas = ArrayList<FilaDeLaTabla>()
        for (tabla in TABLA.findAll(html)) {
            val cabecera = CELDA_DE_CABECERA.findAll(CABECERA_TABLA.find(tabla.value)?.value ?: "")
                .map { spaceEra(htmlToText(it.value)) }.toList()
            fun eraDe(columna: Int) = cabecera.getOrNull(columna)?.let { ERA.find(it)?.value }
            val eraCompletado = eraDe(3)
            val eraAbarcado = eraDe(4)

            val cuerpo = tabla.value.replace(CABECERA_TABLA, "")
            for (fila in FILA.findAll(cuerpo)) {
                val celdas = CELDA.findAll(fila.value)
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
     * Crónicas», «1, 2 y 3 Juan, y Judas» o «1, 2, and 3 John, Jude».
     */
    fun splitNombres(lista: String): List<String> {
        val expandida = lista.replace(NUMEROS_CON_Y) { m ->
            (m.groupValues[1].split(", ") + m.groupValues[2]).joinToString(", ") { "$it ${m.groupValues[3]}" }
        }
        return expandida
            .split(",")
            .flatMap { it.replace(Y_INICIAL, "").split(Y_ENTRE_NOMBRES) }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    /** «EL PENTATEUCO (5 LIBROS):» → «El pentateuco». */
    private fun nombreDelGrupo(titulo: String): String {
        val texto = htmlToText(titulo)
            .replace(PARENTESIS, "")
            .replace(DOS_PUNTOS_FINALES, "")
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

        for (m in TITULO_O_PARRAFO.findAll(cuerpo)) {
            val (etiqueta, atributos, contenido) = Triple(m.groupValues[1], m.groupValues[2], m.groupValues[3])
            if (etiqueta == "h3") {
                grupo = nombreDelGrupo(contenido)
                nombres = null
                resumenes = 0
                continue
            }
            if (grupo == null || CLASE_SE.containsMatchIn(atributos)) continue
            val texto = htmlToText(contenido)
            if (texto.isEmpty()) continue
            if (EMPIEZA_EN_NEGRITA.containsMatchIn(contenido) &&
                ACABA_EN_NEGRITA.containsMatchIn(contenido)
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
        val inicio = TITULO_DATOS.find(html)?.range?.first ?: return emptyList()
        val lista = LISTA.find(html.substring(inicio))?.groupValues?.get(1) ?: ""
        return PUNTO_DE_LISTA.findAll(lista).map { htmlToText(it.value) }.filter { it.isNotEmpty() }.toList()
    }
}
