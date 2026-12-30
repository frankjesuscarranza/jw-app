package es.frank.jwtablet.data

/**
 * Las fechas de la ficha de un libro, dichas en palabras: «c. 41 e. c.» → «Hacia el año 41 de
 * nuestra era». Vienen en el idioma de la Biblia y cada uno abrevia a su manera (en español
 * «a. 443» es antes; en inglés, *after*, después), así que primero se mira de cuál son.
 */
object EraDeLibro {
    private enum class Cuando { JUSTO, CERCA, ANTES, DESPUES }

    /** Las siglas de un idioma: antes y después de nuestra era, y las muletillas de los años. */
    private class Siglas(val idioma: String, val aec: String, val ec: String, cerca: String, antes: String, despues: String) {
        private val muletillas = mapOf(cerca to Cuando.CERCA, antes to Cuando.ANTES, despues to Cuando.DESPUES)
        fun cuando(muletilla: String) = muletillas[muletilla] ?: Cuando.JUSTO

        /** Un año o un tramo («c. 1450-c. 1120») con su era, al final del texto. */
        val fecha: Regex = run {
            val m = "(?:(${muletillas.keys.joinToString("|", transform = Regex::escape)})\\s)?"
            val era = "\\s(${Regex.escape(aec)}|${Regex.escape(ec)})"
            Regex("$m(\\d+)(?:$era)?(?:[-–]$m(\\d+))?$era( \\(\\?\\))?$")
        }
    }

    private val SIGLAS = listOf(
        Siglas("es", "a. e. c.", "e. c.", cerca = "c.", antes = "a.", despues = "d."),
        Siglas("en", "B.C.E.", "C.E.", cerca = "c.", antes = "b.", despues = "a."),
        Siglas("cat", "a. n. e.", "n. e.", cerca = "aprox.", antes = "a.", despues = "d."),
    )

    /**
     * [valor] en palabras. Una fecha sola se dice en [idioma], el de la aplicación; si lleva
     * texto («“En el principio” hasta 1657»), en el suyo, para no mezclar dos en una frase.
     * [abarca]: un tramo es el tiempo que cubre el libro, y no una fecha aproximada.
     */
    fun enPalabras(valor: String, idioma: String, abarca: Boolean = false): String {
        val siglas = SIGLAS.firstOrNull { it.ec in valor }
        val fecha = siglas?.fecha?.find(valor) ?: return valor.mayuscula()
        val antes = valor.substring(0, fecha.range.first)
        val (m1, a1, era1, m2, a2) = fecha.destructured
        val era2 = fecha.groupValues[6]
        val duda = fecha.groupValues[7]
        val lengua = if (antes.isBlank()) idioma else siglas.idioma
        fun era(sigla: String) = if (sigla.isEmpty()) "" else " " + nombreDeEra(lengua, sigla == siglas.aec)

        val dicho = when {
            a2.isEmpty() && antes.isBlank() -> unAnio(lengua, siglas.cuando(m1), a1)
            // «hasta 1657» pide artículo; «entre 1657 y 1473», no.
            a2.isEmpty() && lengua == "es" && antes.endsWith("hasta ") -> "el año $a1"
            a2.isEmpty() && lengua == "cat" && antes.endsWith("fins a ") -> "l'any $a1"
            a2.isEmpty() -> a1
            abarca -> tramo(lengua, siglas.cuando(m1), a1 + era(era1), siglas.cuando(m2), a2)
            else -> entreDos(lengua, siglas.cuando(m1), a1, a2)
        }
        return (antes + dicho + era(era2) + duda).mayuscula()
    }

    private fun nombreDeEra(lengua: String, antes: Boolean) = when (lengua) {
        "en" -> if (antes) "B.C.E." else "C.E."
        "cat" -> if (antes) "abans de la nostra era" else "de la nostra era"
        else -> if (antes) "antes de nuestra era" else "de nuestra era"
    }

    private fun unAnio(lengua: String, cuando: Cuando, anio: String) = when (lengua) {
        "en" -> eligeEn(cuando) + anio
        "cat" -> elige(cuando, "any ", "cap a l'any ", "abans de l'any ", "després de l'any ") + anio
        else -> elige(cuando, "año ", "hacia el año ", "antes del año ", "después del año ") + anio
    }

    /** «c. 60-65»: no se sabe en cuál de esos años. */
    private fun entreDos(lengua: String, cuando: Cuando, desde: String, hasta: String) = when (lengua) {
        "en" -> eligeEn(cuando) + "$desde–$hasta"
        "cat" -> elige(cuando, "anys ", "cap als anys ", "abans dels anys ", "després dels anys ") + "$desde a $hasta"
        else -> elige(cuando, "años ", "hacia los años ", "antes de los años ", "después de los años ") + "$desde a $hasta"
    }

    private fun tramo(lengua: String, c1: Cuando, desde: String, c2: Cuando, hasta: String) = when (lengua) {
        "en" -> eligeEn(c1) + desde + " to " + eligeEn(c2) + hasta
        "cat" -> elige(c1, "de l'any ", "de prop de l'any ", "d'abans de l'any ", "de després de l'any ") + desde +
            elige(c2, " al ", " a prop del ", " a abans del ", " a després del ") + hasta
        else -> elige(c1, "del año ", "de cerca del año ", "de antes del año ", "de después del año ") + desde +
            elige(c2, " al ", " a cerca del ", " a antes del ", " a después del ") + hasta
    }

    private fun eligeEn(cuando: Cuando) = elige(cuando, "", "about ", "before ", "after ")

    private fun elige(cuando: Cuando, justo: String, cerca: String, antes: String, despues: String) = when (cuando) {
        Cuando.JUSTO -> justo
        Cuando.CERCA -> cerca
        Cuando.ANTES -> antes
        Cuando.DESPUES -> despues
    }

    private fun String.mayuscula() = replaceFirstChar { it.uppercaseChar() }
}
