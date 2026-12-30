package es.frank.jwtablet.data

/**
 * La fecha de una entrada de la Biblioteca, sacada de cómo la escribe: «La Atalaya 1994»,
 * «8 de enero», «julio», «Núm. 2» o el año que acompaña a un libro. Vale para los tres
 * idiomas de la app.
 */
object FechaDeEntrada {
    private val ANIO = Regex("(?<!\\d)(?:18|19|20)\\d\\d(?!\\d)")
    private val NUMERO = Regex("^(?:n[uú]m|no|n[º°])\\.?\\s*(\\d{1,2})\\b", RegexOption.IGNORE_CASE)
    private val DIA = Regex("(?<!\\d)\\d{1,2}(?!\\d)")
    private val PALABRA = Regex("\\p{L}+")

    /** Los meses, sin tildes, en español, inglés y catalán. */
    private val MESES: Map<String, Int> = HashMap<String, Int>().apply {
        listOf(
            "enero january gener", "febrero february febrer", "marzo march marc", "abril april abril",
            "mayo may maig", "junio june juny", "julio july juliol", "agosto august agost",
            "septiembre september setembre setiembre", "octubre october octubre",
            "noviembre november novembre", "diciembre december desembre",
        ).forEachIndexed { i, nombres -> nombres.split(' ').forEach { put(it, i + 1) } }
    }

    /** El año, si lo dice; de un período («1986-2026»), el último. */
    fun anio(e: WolEntry): Int? =
        (ANIO.findAll(e.detail).lastOrNull() ?: ANIO.findAll(e.title).lastOrNull())?.value?.toInt()

    private val ANIO_DE_MES = Regex(",?(?:\\s+del?)?\\s+20\\d\\d(?!\\d)")

    /** «28 de diciembre de 2026 a 3 de enero de 2027» → «28 de diciembre a 3 de enero». */
    fun sinAnio(semana: String): String = ANIO_DE_MES.replace(semana, "")

    /** El primer mes que se nombra, de 1 a 12. */
    private fun mes(titulo: String): Int? = PALABRA.findAll(titulo).firstNotNullOfOrNull {
        MESES[FiltroDeBiblioteca.simplificar(it.value)]
    }

    /** Un número que crece con la fecha, o null si la entrada no lleva ninguna. */
    fun de(e: WolEntry): Int? {
        val anio = anio(e)
        val mes = mes(e.title)
        val numero = if (mes == null) NUMERO.find(e.title.trim())?.groupValues?.get(1)?.toInt() else null
        if (anio == null && mes == null && numero == null) return null
        val dia = if (mes == null) 0 else DIA.find(e.title)?.value?.toInt() ?: 0
        return (anio ?: 0) * 10_000 + (mes ?: numero ?: 0) * 100 + dia
    }

    /** ¿Es una semana de la Guía de actividades («4-10 de enero», «29 de enero a 4 de febrero»)? */
    fun esSemana(titulo: String): Boolean =
        titulo.length < 48 && titulo.any { it.isDigit() } && mes(titulo) != null &&
            PALABRA.findAll(titulo).all { it.value.length <= 2 || MESES[FiltroDeBiblioteca.simplificar(it.value)] != null }
}
