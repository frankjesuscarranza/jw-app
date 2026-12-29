package es.frank.jwtablet.data

/**
 * La portada de una publicación citada, a partir de cómo se cita: «rr 173 párr. 6» es el
 * libro «rr» y «w25.08 31» es La Atalaya de agosto de 2025. Las sirve jw.org con una
 * dirección fija por símbolo; de las revistas antiguas no hay, y sale el icono.
 */
object Portadas {
    /** Qué publicación es, y de qué número («202508») si es una revista. */
    data class Publicacion(val simbolo: String, val numero: String = "")

    private const val RAIZ = "https://cms-imgp.jw-cdn.org/img/p"
    private val MENSUAL = Regex("^(w|wp|g|mwb|km)(\\d\\d)\\.(\\d\\d?)(?!\\d)")
    private val ANTIGUA = Regex("^(w|wp|g|km)(\\d\\d)(?!\\d)")
    private val SIMBOLO = Regex("^([a-z]{1,6}(?:-\\d)?)(?=[\\s ])")
    private val DE_ESTUDIO = Regex("\\((?:estudio|study|estudi)\\)", RegexOption.IGNORE_CASE)

    /** Las que las guías citan a veces solo por su nombre («lección 57»). */
    private val POR_NOMBRE = listOf(
        "Lecciones que aprendo" to "lfb", "Lessons You Can Learn" to "lfb",
        "¡Disfrute de la vida" to "lff", "Enjoy Life Forever" to "lff",
        "Hacer discípulos" to "lmd", "Love People" to "lmd",
        "Seamos mejores lectores" to "th", "Apply Yourself" to "th",
        "Cantemos con gozo" to "sjj", "Sing Out Joyfully" to "sjj",
    )

    fun publicacion(etiqueta: String, nombre: String = ""): Publicacion? {
        val limpia = etiqueta.trim()
        MENSUAL.find(limpia)?.let { m ->
            val (simbolo, anio, mes) = m.destructured
            return Publicacion(simbolo, "20$anio${mes.padStart(2, '0')}")
        }
        ANTIGUA.find(limpia)?.let { return Publicacion(it.groupValues[1], SIN_PORTADA) }
        POR_NOMBRE.firstOrNull { nombre.startsWith(it.first) }?.let { return Publicacion(it.second) }
        if (DE_ESTUDIO.containsMatchIn(nombre)) {
            val fecha = FechaDeEntrada.de(WolEntry(title = nombre)) ?: return Publicacion("w", SIN_PORTADA)
            return Publicacion("w", "${fecha / 100}")
        }
        return SIMBOLO.find(limpia)?.let { Publicacion(it.groupValues[1]) }
    }

    /** Dónde puede estar la portada, por orden: la del idioma [codigo] y la que vale para todos. */
    fun direcciones(publicacion: Publicacion?, codigo: String): List<String> {
        val (simbolo, numero) = publicacion ?: return emptyList()
        return when {
            numero == SIN_PORTADA -> emptyList()
            numero.isNotEmpty() -> listOf("$RAIZ/$simbolo/$numero/$codigo/pt/${simbolo}_${codigo}_${numero}_xs.jpg")
            else -> listOf(codigo, "univ").map { "$RAIZ/$simbolo/$it/pt/${simbolo}_${it}_xs.jpg" }
        }
    }

    private const val SIN_PORTADA = "-"

    // Las que no han llegado: no se vuelven a pedir cada vez que la fila asoma, pero sí al
    // cabo de un rato, por si solo faltaba la conexión.
    private const val DESCANSO_MS = 5 * 60 * 1000L
    private val fallidas = HashMap<String, Long>()

    @Synchronized
    fun haFallado(direccion: String) {
        fallidas[direccion] = System.currentTimeMillis()
    }

    /** La primera que merece la pena pedir, o null si no queda ninguna. */
    @Synchronized
    fun elegir(direcciones: List<String>): String? =
        direcciones.firstOrNull { System.currentTimeMillis() - (fallidas[it] ?: 0L) > DESCANSO_MS }
}
