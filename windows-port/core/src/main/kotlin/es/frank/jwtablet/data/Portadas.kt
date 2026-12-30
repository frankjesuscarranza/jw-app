package es.frank.jwtablet.data

import java.util.Locale

/**
 * La portada de una publicación citada, a partir de cómo se cita: «rr 173 párr. 6» es el
 * libro «rr» y «w25.08 31» es La Atalaya de agosto de 2025. Las sirve jw.org con una
 * dirección fija por símbolo; de las revistas de antes de 2011 no hay, y sale el icono.
 */
object Portadas {
    /** Qué publicación es, y de qué número («202508») si es una revista. */
    data class Publicacion(val simbolo: String, val numero: String = "")

    private const val RAIZ = "https://cms-imgp.jw-cdn.org/img/p"
    private val MENSUAL = Regex("^(w|wp|g|mwb|km)(\\d\\d)\\.(\\d\\d?)(?!\\d)")
    /** «w12 15/1», de cuando salían dos al mes: el 1, la del público; el 15, la de estudio. */
    private val QUINCENAL = Regex("^w(1[1-5]) (\\d\\d?)/(\\d\\d?)(?!\\d)")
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
        QUINCENAL.find(limpia)?.let { m ->
            // En inglés va delante el mes; como el día solo es 1 o 15, se sabe cuál es cuál.
            val (anio, a, b) = m.destructured
            val (dia, mes) = if (a == "15" || (a == "1" && b != "15")) a to b else b to a
            if (dia == "1" || dia == "15") return quincenal(2000 + anio.toInt(), mes.toInt(), dia.toInt())
        }
        ANTIGUA.find(limpia)?.let { return Publicacion(it.groupValues[1], SIN_PORTADA) }
        POR_NOMBRE.firstOrNull { nombre.startsWith(it.first) }?.let { return Publicacion(it.second) }
        if (DE_ESTUDIO.containsMatchIn(nombre)) {
            val fecha = FechaDeEntrada.de(WolEntry(title = nombre)) ?: return Publicacion("w", SIN_PORTADA)
            return Publicacion("w", "${fecha / 100}")
        }
        return SIMBOLO.find(limpia)?.let { Publicacion(it.groupValues[1]) }
    }

    private fun quincenal(anio: Int, mes: Int, dia: Int) =
        Publicacion(if (dia == 1) "wp" else "w", "%04d%02d%02d".format(Locale.ROOT, anio, mes, dia))

    /**
     * La publicación de una entrada de la Biblioteca. La página de wol solo trae la portada de
     * las más nuevas, pero jw.org las tiene casi todas: el símbolo está en su enlace o en su
     * título («Razonamiento (rs)»), y el número de una revista, en su fecha.
     */
    fun deEntrada(e: WolEntry): Publicacion? {
        if (e.kind != "indice") return null
        if (e.icon == "w" || e.icon == "g" || e.icon == "mwb") return revista(e)
        val simbolo = (EN_LA_RUTA.find(e.path) ?: EN_EL_TITULO.find(e.title))?.groupValues?.get(1) ?: return null
        // De los anuarios solo hay desde 2010, y de las «Noticias del Reino», ninguna.
        val anuario = ANUARIO.find(simbolo)?.groupValues?.get(1)?.toInt()
        if (simbolo.startsWith("kn") || (anuario != null && anuario !in 10..17)) return null
        return Publicacion(simbolo)
    }

    private fun revista(e: WolEntry): Publicacion? {
        val anio = ANIO_EN_LA_RUTA.findAll(e.path).lastOrNull()?.groupValues?.get(1)?.toInt() ?: return null
        val fecha = FechaDeEntrada.de(e.copy(detail = "$anio")) ?: return null
        val mes = fecha / 100 % 100
        val dia = fecha % 100
        if (anio < 2011 || mes == 0) return null
        val sencilla = e.icon == "w" && SENCILLA.containsMatchIn(FiltroDeBiblioteca.simplificar(e.path))
        val numero = "%04d%02d".format(Locale.ROOT, anio, mes)
        return when {
            sencilla -> Publicacion("ws", if (dia > 0) "$numero$dia" else numero)
            e.icon != "w" -> Publicacion(e.icon, numero)
            dia == 1 || dia == 15 -> quincenal(anio, mes, dia)
            // «Núm. 2» es de la edición para el público; «febrero», de la de estudio.
            e.title.any { it.isDigit() } -> Publicacion("wp", numero)
            else -> Publicacion("w", numero)
        }
    }

    private val EN_LA_RUTA = Regex("/wol/publication/[^/]+/[^/]+/([A-Za-z][A-Za-z0-9-]*)$")
    private val EN_EL_TITULO = Regex("\\(([A-Za-z][A-Za-z0-9-]*)\\)\\s*$")
    private val ANUARIO = Regex("^yb(\\d\\d)$")
    private val ANIO_EN_LA_RUTA = Regex("-(20\\d\\d)(?=/|$)")
    private val SENCILLA = Regex("sencillo|simplified|senzill")

    /** Dónde puede estar la portada, por orden: la del idioma [codigo] y la que vale para todos. */
    fun direcciones(publicacion: Publicacion?, codigo: String): List<String> {
        val (simbolo, numero) = publicacion ?: return emptyList()
        return when {
            numero == SIN_PORTADA -> emptyList()
            numero.isNotEmpty() -> listOf("$RAIZ/$simbolo/$numero/$codigo/pt/${simbolo}_${codigo}_${numero}_xs.jpg")
            else -> listOf(codigo, "univ").map { "$RAIZ/$simbolo/$it/pt/${simbolo}_${it}_xs.jpg" }
        }
    }

    /**
     * Las de una entrada de la Biblioteca: la que trae la página y, si no trae o no llega, las de
     * jw.org. Primero la que vale para todos los idiomas, que es cuadrada como su hueco.
     */
    fun direcciones(e: WolEntry, codigo: String): List<String> =
        listOf(e.image).filter { it.isNotEmpty() } + direcciones(deEntrada(e), codigo).reversed()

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
