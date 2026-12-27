package es.frank.jwtablet.estudio

import kotlinx.serialization.Serializable
import java.net.URLEncoder
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Tipo de contenido de un estudio. Los nombres se guardan en el archivo: no renombrarlos. */
enum class Tipo { INVESTIGACION, DISCURSO, NOTICIAS }

@Serializable
data class Pregunta(val texto: String, val resuelta: Boolean = false)

/** Un estudio personal: el tema de una semana o, si [semana] es null, una idea sin fecha. */
@Serializable
data class Estudio(
    val id: Long,
    val tema: String,
    val tipo: Tipo = Tipo.INVESTIGACION,
    /** Enlace a la publicación. Solo se guarda la dirección, nunca su contenido. */
    val enlace: String = "",
    /** El lunes de su semana, en formato AAAA-MM-DD. */
    val semana: String? = null,
    val notas: String = "",
    val preguntas: List<Pregunta> = emptyList(),
    /** Citas bíblicas tal como se escriben: «Juan 13:34». */
    val textos: List<String> = emptyList(),
    /** Respuesta a «¿Qué voy a hacer con esto?». */
    val aplicar: String = "",
    val aplicado: Boolean = false,
    val terminado: Boolean = false,
) {
    val preguntasAbiertas: Int get() = preguntas.count { !it.resuelta }
}

/** Los cuatro pasos de un estudio, en orden. */
enum class Paso { ELEGIR, PREPARAR, ESTUDIAR, APLICAR }

enum class EstadoSemana { ESTUDIADA, ACTUAL, PAUSA }

/** Todo lo que guarda la pestaña Estudio. Es inmutable: cada cambio devuelve una copia. */
@Serializable
data class Cuaderno(
    val estudios: List<Estudio> = emptyList(),
    /** Día de estudio: 1 = lunes … 7 = domingo. */
    val dia: Int = 1,
    /** Semanas en las que el estudio se ha pasado al día siguiente. */
    val movidas: Set<String> = emptySet(),
    /** Tareas de «También esta semana» ya hechas, por semana. */
    val tareas: Map<String, Set<Int>> = emptyMap(),
    /** Avisos que se han tocado alguna vez; los demás están apagados. */
    val avisos: Map<TipoAviso, AjusteAviso> = emptyMap(),
    /** Perfil: es opcional y no sale del dispositivo. [foto] es un archivo de la app. */
    val nombre: String = "",
    val foto: String? = null,
) {
    fun deSemana(lunes: LocalDate): Estudio? = lunes.toString().let { s -> estudios.find { it.semana == s } }

    fun estudiada(lunes: LocalDate): Boolean = deSemana(lunes)?.terminado == true

    val ideas: List<Estudio> get() = estudios.filter { it.semana == null }

    /** El domingo no se puede pasar al día siguiente: ya sería otra semana. */
    val puedeMoverse: Boolean get() = dia < 7

    fun movida(lunes: LocalDate): Boolean = puedeMoverse && lunes.toString() in movidas

    /** Fecha en la que toca estudiar esa semana. */
    fun fechaDeEstudio(lunes: LocalDate): LocalDate =
        lunes.plusDays((dia - 1 + if (movida(lunes)) 1 else 0).toLong())

    /**
     * Semana que se enseña al entrar: la actual o, si su día de estudio ya pasó sin tema
     * elegido, la siguiente, que es la que todavía se puede organizar a tiempo.
     */
    fun semanaQueToca(hoy: LocalDate): LocalDate {
        val actual = lunesDe(hoy)
        val perdida = deSemana(actual) == null && hoy.isAfter(fechaDeEstudio(actual))
        return if (perdida) actual.plusWeeks(1) else actual
    }

    fun cambiar(id: Long, cambio: (Estudio) -> Estudio): Cuaderno =
        copy(estudios = estudios.map { if (it.id == id) cambio(it) else it })

    /**
     * Cambia el día de estudio. Los temas van por semanas, así que ninguno se mueve de la
     * suya; lo que se hubiera pasado al día siguiente del día viejo deja de valer.
     */
    fun cambiarDia(nuevo: Int): Cuaderno = if (nuevo == dia) this else copy(dia = nuevo, movidas = emptySet())

    fun quitar(id: Long): Cuaderno = copy(estudios = estudios.filter { it.id != id })

    /** Pone un tema en una semana; el que hubiera vuelve a las ideas, sin perder nada. */
    fun poner(id: Long, lunes: LocalDate): Cuaderno {
        val semana = lunes.toString()
        return copy(
            estudios = estudios.map {
                when {
                    it.id == id -> it.copy(semana = semana)
                    it.semana == semana -> it.copy(semana = null)
                    else -> it
                }
            }
        )
    }

    /** Añade un tema nuevo a una semana o, sin semana, a las ideas. */
    fun anadir(tema: String, enlace: String, tipo: Tipo, lunes: LocalDate?): Cuaderno {
        val id = (estudios.maxOfOrNull { it.id } ?: 0L) + 1
        val con = copy(
            estudios = estudios + Estudio(id = id, tema = tema.trim(), tipo = tipo, enlace = limpiarEnlace(enlace))
        )
        return if (lunes == null) con else con.poner(id, lunes)
    }

    /**
     * Termina un estudio o lo vuelve a abrir. Una idea terminada sin fecha cuenta para la
     * semana de [hoy] si esa semana no tiene tema.
     */
    fun alternarTerminado(id: Long, hoy: LocalDate): Cuaderno {
        val lunes = lunesDe(hoy)
        val libre = deSemana(lunes) == null
        return cambiar(id) {
            it.copy(
                terminado = !it.terminado,
                semana = it.semana ?: if (!it.terminado && libre) lunes.toString() else null,
            )
        }
    }

    fun alternarMovida(lunes: LocalDate): Cuaderno = lunes.toString().let {
        copy(movidas = if (it in movidas) movidas - it else movidas + it)
    }

    fun alternarTarea(lunes: LocalDate, tarea: Int): Cuaderno {
        val semana = lunes.toString()
        val hechas = tareas[semana].orEmpty()
        return copy(tareas = tareas + (semana to if (tarea in hechas) hechas - tarea else hechas + tarea))
    }

    fun primeraLibre(lunes: LocalDate): LocalDate =
        generateSequence(lunes) { it.plusWeeks(1) }.first { deSemana(it) == null }

    /**
     * Semanas de estudio acumuladas. Una semana perdida queda en pausa y no borra lo
     * avanzado; la cuenta se corta tras [PAUSAS_MAXIMAS] semanas seguidas sin estudiar.
     * La semana en curso no cuenta como perdida, y las hechas por adelantado ya suman.
     */
    fun constancia(hoy: LocalDate): Int {
        val actual = lunesDe(hoy)
        var lunes = if (estudiada(actual)) actual else actual.minusWeeks(1)
        var cuenta = adelantadas(actual).size
        var hueco = 0
        while (hueco < PAUSAS_MAXIMAS) {
            if (estudiada(lunes)) {
                cuenta++
                hueco = 0
            } else {
                hueco++
            }
            lunes = lunes.minusWeeks(1)
        }
        return cuenta
    }

    /** Semanas siguientes a [actual], seguidas, cuyo estudio ya está terminado. */
    private fun adelantadas(actual: LocalDate): List<LocalDate> =
        generateSequence(actual.plusWeeks(1)) { it.plusWeeks(1) }.takeWhile { estudiada(it) }.toList()

    /**
     * Las últimas semanas, de la más antigua a la actual, sin las anteriores al primer
     * estudio, y las siguientes que ya se hayan adelantado.
     */
    fun mapa(hoy: LocalDate, cuantas: Int = 6): List<Pair<LocalDate, EstadoSemana>> {
        val actual = lunesDe(hoy)
        val primera = estudios.mapNotNull { it.semana }.minOrNull()?.let(LocalDate::parse) ?: actual
        return (cuantas - 1 downTo 0).map { actual.minusWeeks(it.toLong()) }
            .filter { it == actual || !it.isBefore(primera) }
            .map {
                it to when {
                    estudiada(it) -> EstadoSemana.ESTUDIADA
                    it == actual -> EstadoSemana.ACTUAL
                    else -> EstadoSemana.PAUSA
                }
            } + adelantadas(actual).map { it to EstadoSemana.ESTUDIADA }
    }

    /** Busca en temas, notas, textos y preguntas, sin distinguir acentos ni mayúsculas. */
    fun buscar(texto: String, tipo: Tipo? = null, soloAbiertas: Boolean = false): List<Estudio> {
        val q = normalizar(texto.trim())
        return estudios
            .filter { tipo == null || it.tipo == tipo }
            .filter { !soloAbiertas || it.preguntasAbiertas > 0 }
            .filter { e ->
                q.isEmpty() || (listOf(e.tema, e.notas, e.aplicar) + e.textos + e.preguntas.map { it.texto })
                    .any { q in normalizar(it) }
            }
            .sortedByDescending { it.semana.orEmpty() } // las ideas, sin semana, quedan al final
    }

    companion object {
        const val PAUSAS_MAXIMAS = 3
    }
}

/** Pasos ya hechos. Preparar pide la fuente y al menos una pregunta que responder. */
fun Estudio.pasosHechos(): Set<Paso> = if (terminado) Paso.entries.toSet() else buildSet {
    add(Paso.ELEGIR)
    if (enlace.isNotBlank() && preguntas.isNotEmpty()) add(Paso.PREPARAR)
    if (notas.isNotBlank()) add(Paso.ESTUDIAR)
    if (aplicar.isNotBlank()) add(Paso.APLICAR)
}

fun lunesDe(fecha: LocalDate): LocalDate = fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** Deja solo direcciones web; admite pegarlas sin «https://». Lo demás se descarta. */
fun limpiarEnlace(texto: String): String {
    val t = texto.trim()
    return when {
        t.isEmpty() || t.any { it.isWhitespace() } -> ""
        t.startsWith("https://", ignoreCase = true) || t.startsWith("http://", ignoreCase = true) -> t
        "://" !in t && Regex("^[\\w-]+(\\.[\\w-]+)+(/.*)?$").matches(t) -> "https://$t"
        else -> ""
    }
}

/** Sitio al que lleva un enlace, para el botón «Abrir en…»; null si no es oficial. */
fun sitioDe(enlace: String): String? {
    val host = enlace.substringAfter("://", "").substringBefore('/').substringBefore('?').lowercase()
    return when {
        host == "wol.jw.org" -> "wol.jw.org"
        host == "jw.org" || host == "www.jw.org" -> "jw.org"
        else -> null
    }
}

/** Dirección de una cita bíblica en la Biblioteca en línea. */
fun enlaceDeTexto(cita: String, ingles: Boolean): String {
    val base = if (ingles) "https://wol.jw.org/en/wol/l/r1/lp-e?q=" else "https://wol.jw.org/es/wol/l/r4/lp-s?q="
    return base + URLEncoder.encode(cita.trim(), "UTF-8")
}

private val MARCAS = Regex("\\p{Mn}+")

private fun normalizar(texto: String): String =
    MARCAS.replace(Normalizer.normalize(texto, Normalizer.Form.NFD), "").lowercase()
