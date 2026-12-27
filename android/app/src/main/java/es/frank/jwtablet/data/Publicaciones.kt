package es.frank.jwtablet.data

import es.frank.jwtablet.ui.T

/**
 * Convierte las referencias abreviadas de las publicaciones («w24.07 25 párrs. 18, 19»)
 * en un texto que se entiende a la primera («La Atalaya de julio de 2024, página 25,
 * párrafos 18 y 19»). Vale para cualquier pantalla de la app que enseñe una referencia.
 */
object Publicaciones {
    // El idioma sale de T, que es quien sabe el idioma de la app (y el forzado de los tests).


    data class Referencia(
        /** P. ej. «La Atalaya de julio de 2024». Si no se reconoce, la referencia tal cual. */
        val publicacion: String,
        /** P. ej. «página 25, párrafos 18 y 19». Vacío si no hay o no se entiende. */
        val detalle: String,
        /** Dirección del número en jw.org, si se pudo deducir. */
        val enlace: String?,
    ) {
        val texto: String get() = if (detalle.isBlank()) publicacion else "$publicacion, $detalle"
    }

    fun describir(referencia: String): Referencia {
        val limpia = referencia.replace(' ', ' ').replace(' ', ' ').trim()

        // Desde 2016: símbolo + año + «.» + mes → «w24.07».
        MENSUAL.find(limpia)?.let { m ->
            val (simbolo, anio, mes, resto) = m.destructured
            val nombre = NOMBRES[simbolo]
            val nombreMes = MESES.getOrNull(mes.toInt() - 1)
            if (nombre != null && nombreMes != null) {
                val completo = anioCompleto(anio)
                return Referencia(
                    publicacion = when {
                        en -> "$nombre, $nombreMes $completo"
                        ca -> "$nombre ${deCa(nombreMes)}$nombreMes de $completo"
                        else -> "$nombre de $nombreMes de $completo"
                    },
                    detalle = detalle(resto),
                    enlace = enlace(simbolo, "%04d%02d".format(completo, mes.toInt())),
                )
            }
        }

        // Antes: símbolo + año + día/mes → «w98 15/1».
        QUINCENAL.find(limpia)?.let { m ->
            val (simbolo, anio, dia, mes, resto) = m.destructured
            val nombre = NOMBRES[simbolo]
            val nombreMes = MESES.getOrNull(mes.toInt() - 1)
            if (nombre != null && nombreMes != null) {
                val completo = anioCompleto(anio)
                return Referencia(
                    publicacion = when {
                        en -> "$nombre, $nombreMes ${dia.toInt()}, $completo"
                        ca -> "$nombre del ${dia.toInt()} ${deCa(nombreMes)}$nombreMes de $completo"
                        else -> "$nombre del ${dia.toInt()} de $nombreMes de $completo"
                    },
                    detalle = detalle(resto),
                    enlace = enlace(simbolo, "%04d%02d%02d".format(completo, mes.toInt(), dia.toInt())),
                )
            }
        }

        return Referencia(publicacion = limpia, detalle = "", enlace = null)
    }

    /** «25 párrs. 18, 19» → «página 25, párrafos 18 y 19». Si algo no cuadra, se deja como viene. */
    private fun detalle(resto: String): String {
        val texto = resto.trim()
        if (texto.isEmpty()) return ""
        val partes = texto.split(';').map { parte ->
            val m = PAGINAS.matchEntire(parte.trim()) ?: return texto
            val paginas = enumerar(
                m.groupValues[1],
                t3("página", "page", "pàgina"),
                t3("páginas", "pages", "pàgines"),
            ) ?: return texto
            val parrafos = m.groupValues[2].takeIf { it.isNotBlank() }
                ?.let {
                    enumerar(
                        it,
                        t3("párrafo", "paragraph", "paràgraf"),
                        t3("párrafos", "paragraphs", "paràgrafs"),
                    ) ?: return texto
                }
            listOfNotNull(paginas, parrafos).joinToString(", ")
        }
        return partes.joinToString("; ")
    }

    /** «18, 19» → «párrafos 18 y 19»; «1-3» → «párrafos 1 a 3»; «5» → «párrafo 5». */
    private fun enumerar(lista: String, singular: String, plural: String): String? {
        val elementos = lista.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (elementos.isEmpty() || elementos.any { !NUMERO.matches(it) }) return null
        val legibles = elementos.map { it.replace("-", if (en) " to " else " a ") }
        val uno = legibles.size == 1 && !elementos[0].contains('-')
        val juntos = if (legibles.size == 1) legibles[0]
        else legibles.dropLast(1).joinToString(", ") + t3(" y ", " and ", " i ") + legibles.last()
        return "${if (uno) singular else plural} $juntos"
    }

    private fun anioCompleto(dosCifras: String): Int =
        dosCifras.toInt().let { if (it >= 50) 1900 + it else 2000 + it }

    private fun enlace(simbolo: String, numero: String): String? =
        if (simbolo in CON_ENLACE) {
            "https://www.jw.org/finder?wtlocale=${Api.CODIGO}&pub=$simbolo&issue=$numero"
        } else {
            null
        }

    private val en: Boolean get() = T.en
    private val ca: Boolean get() = T.ca

    private fun t3(es: String, en: String, ca: String) = when {
        this.en -> en
        this.ca -> ca
        else -> es
    }

    /** En catalán, «de maig» pero «d'abril»: la preposición según empiece el mes. */
    private fun deCa(mes: String) = if (mes.first() in "aeiou") "d'" else "de "

    private val NOMBRES: Map<String, String> get() = when {
        en -> mapOf(
            "w" to "The Watchtower",
            "wp" to "The Watchtower (Public Edition)",
            "g" to "Awake!",
            "mwb" to "Our Christian Life and Ministry Meeting Workbook",
            "km" to "Our Kingdom Ministry",
        )
        // En catalán solo los títulos seguros; un símbolo sin nombre se deja tal cual.
        ca -> mapOf(
            "w" to "La Torre de Guaita",
            "wp" to "La Torre de Guaita (edició per al públic)",
        )
        else -> mapOf(
            "w" to "La Atalaya",
            "wp" to "La Atalaya (edición para el público)",
            "g" to "¡Despertad!",
            "mwb" to "Guía de actividades",
            "km" to "Nuestro Ministerio del Reino",
        )
    }
    private val CON_ENLACE = setOf("w", "wp", "g", "mwb")
    private val MESES: List<String> get() = when {
        en -> listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December",
        )
        ca -> listOf(
            "gener", "febrer", "març", "abril", "maig", "juny",
            "juliol", "agost", "setembre", "octubre", "novembre", "desembre",
        )
        else -> listOf(
            "enero", "febrero", "marzo", "abril", "mayo", "junio",
            "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
        )
    }
    private val MENSUAL = Regex("^([a-z]+)(\\d\\d)\\.(\\d\\d?)(?=\\s|$)(.*)$")
    private val QUINCENAL = Regex("^([a-z]+)(\\d\\d) (\\d\\d?)/(\\d\\d?)(?=\\s|$)(.*)$")
    private val PAGINAS = Regex("^(?:(?:págs?|pp?)\\.\\s*)?([\\d,\\s-]+?)(?:\\s*(?:párrs?\\.|pars?\\.|¶¶?|§§?)\\s*([\\d,\\s-]+))?$")
    private val NUMERO = Regex("\\d+(-\\d+)?")
}
