package es.frank.jwtablet.bible

import java.text.NumberFormat
import java.util.Locale

/**
 * Medidas antiguas en el texto bíblico: detección y conversión a unidades actuales
 * (equivalencias del apéndice B14 de la Traducción del Nuevo Mundo).
 *
 * Solo se marca una medida cuando lleva una cantidad delante («300 codos», «un efá»,
 * «medio siclo»): así «apoyados sobre sus codos» o «comer con los dedos» no cuentan.
 */
object Medidas {

    /** Un tramo del texto que es una medida, con su conversión ya redactada. */
    data class Medida(val start: Int, val end: Int, val etiqueta: String)

    private enum class Tipo { LONGITUD, CAPACIDAD, PESO }

    private class Unidad(
        /** Alternativas de la palabra, en regex y minúsculas («codos?»). */
        val patron: String,
        val tipo: Tipo? = null,
        /** cm, L o g por unidad. */
        val factor: Double = 0.0,
        val nota: String? = null,
        /** Redacción propia: recibe la cantidad y la frase original. */
        val propia: ((Double, String) -> String)? = null,
    ) {
        /** El patrón exacto compilado una sola vez (antes se compilaba por palabra probada). */
        val exacto: Regex by lazy { Regex("^(?:$patron)$") }
    }

    // Precios orientativos del metal (€/g), para dar una idea; ajustar de vez en cuando.
    private const val PLATA_EUR_G = 1.7
    private const val ORO_EUR_G = 130.0

    private val UNIDADES = listOf(
        Unidad("codos?", Tipo.LONGITUD, 44.5),
        Unidad("palmos?", Tipo.LONGITUD, 22.2),
        Unidad("brazas?", Tipo.LONGITUD, 180.0),
        Unidad("cañas?", Tipo.LONGITUD, 311.0),
        Unidad("estadios?", Tipo.LONGITUD, 18_500.0),
        Unidad("millas?", Tipo.LONGITUD, 147_950.0),
        Unidad("efás?|efas?", Tipo.CAPACIDAD, 22.0),
        Unidad("batos?", Tipo.CAPACIDAD, 22.0),
        Unidad("coros?", Tipo.CAPACIDAD, 220.0),
        Unidad("hómeres?|homers?", Tipo.CAPACIDAD, 220.0),
        Unidad("hin", Tipo.CAPACIDAD, 3.67),
        Unidad("seahs?", Tipo.CAPACIDAD, 7.33),
        Unidad("gómeres?|gomers?", Tipo.CAPACIDAD, 2.2),
        Unidad("cabs?", Tipo.CAPACIDAD, 1.22),
        Unidad("logs?", Tipo.CAPACIDAD, 0.31),
        Unidad("talentos?", Tipo.PESO, 34_200.0, nota = "si es el griego, 20,4 kg"),
        Unidad("minas?", Tipo.PESO, 570.0, nota = "si es la griega, 340 g"),
        Unidad("siclos?", Tipo.PESO, 11.4),
        Unidad("pim", Tipo.PESO, 7.8),
        Unidad("geras?", Tipo.PESO, 0.57),
        Unidad("libras?", Tipo.PESO, 327.0),
        Unidad("didracmas?", Tipo.PESO, 6.8),
        Unidad("tetradracmas?|estateros?", Tipo.PESO, 13.6),
        Unidad("dracmas?", Tipo.PESO, 3.4),
        Unidad(
            "denarios?",
            propia = { n, _ ->
                if (n <= 1.0) "1 denario: moneda de plata, el salario de un día"
                else "${numero(n)} denarios ≈ el salario de ${numero(n)} días de trabajo"
            },
        ),
        Unidad("leptones?", propia = { _, frase -> "$frase: la moneda de menor valor, de cobre" }),
        Unidad("cuadrantes?", propia = { _, frase -> "$frase = 2 leptones (moneda de cobre)" }),
    )

    private val PALABRAS = mapOf(
        "un" to 1.0, "una" to 1.0, "dos" to 2.0, "tres" to 3.0, "cuatro" to 4.0,
        "cinco" to 5.0, "seis" to 6.0, "siete" to 7.0, "ocho" to 8.0, "nueve" to 9.0,
        "diez" to 10.0, "once" to 11.0, "doce" to 12.0, "quince" to 15.0,
        "veinte" to 20.0, "treinta" to 30.0, "cuarenta" to 40.0, "cincuenta" to 50.0,
        "sesenta" to 60.0, "setenta" to 70.0, "ochenta" to 80.0, "noventa" to 90.0,
        "cien" to 100.0, "mil" to 1000.0,
    )

    private val DETECTOR = run {
        val unidades = UNIDADES.joinToString("|") { "(?:${it.patron})" }
        val numero = "\\d{1,3}(?:\\.\\d{3})+|\\d+(?:,\\d+)?|" +
            PALABRAS.keys.joinToString("|") + "|medi[oa]"
        Regex("\\b($numero)\\s+($unidades)\\b(\\s+y\\s+medi[oa])?(\\s+de\\s+(?:oro|plata))?", RegexOption.IGNORE_CASE)
    }

    private val COMA = NumberFormat.getNumberInstance(Locale("es", "ES")).apply { maximumFractionDigits = 1 }
    private val ENTERO = NumberFormat.getNumberInstance(Locale("es", "ES")).apply { maximumFractionDigits = 0 }

    private fun numero(v: Double): String = COMA.format(v)

    /** Las medidas que hay en [texto], en orden. */
    fun en(texto: String): List<Medida> = DETECTOR.findAll(texto).mapNotNull { m ->
        val bruto = m.groupValues[1].lowercase()
        var cantidad = bruto.replace(".", "").replace(',', '.').toDoubleOrNull()
            ?: PALABRAS[bruto]
            ?: (if (bruto.startsWith("medi")) 0.5 else null)
            ?: return@mapNotNull null
        if (m.groupValues[3].isNotEmpty()) cantidad += 0.5
        val palabra = m.groupValues[2].lowercase()
        val unidad = UNIDADES.firstOrNull { it.exacto.matches(palabra) }
            ?: return@mapNotNull null
        val metal = m.groupValues[4].trim().removePrefix("de ").trim().ifEmpty { null }
        // El subrayado llega hasta «y medio», pero no incluye «de oro/plata».
        val fin = m.range.last + 1 - m.groupValues[4].length
        val frase = texto.substring(m.range.first, fin)
        Medida(m.range.first, fin, etiqueta(unidad, cantidad, frase, metal))
    }.toList()

    private fun etiqueta(u: Unidad, n: Double, frase: String, metal: String?): String {
        u.propia?.let { return it(n, frase) }
        val total = n * u.factor
        val valor = when (u.tipo!!) {
            Tipo.LONGITUD -> when {
                total >= 100_000 -> "${numero(total / 100_000)} km"
                total >= 100 -> "${numero(total / 100)} m"
                else -> "${numero(total)} cm"
            }
            Tipo.CAPACIDAD -> "${numero(total)} L"
            Tipo.PESO -> if (total >= 1000) "${numero(total / 1000)} kg" else "${numero(total)} g"
        }
        val sb = StringBuilder("$frase ≈ $valor")
        if (metal != null && u.tipo == Tipo.PESO) {
            val precio = if (metal == "oro") ORO_EUR_G else PLATA_EUR_G
            sb.append(" de $metal (≈ ${ENTERO.format(total * precio)} € hoy)")
        }
        u.nota?.let { sb.append(" (${it})") }
        return sb.toString()
    }
}
