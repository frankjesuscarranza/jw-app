package es.frank.jwtablet.estudio

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime

/** Avisos que se pueden activar. Los nombres se guardan en el archivo: no renombrarlos. */
enum class TipoAviso {
    /** El día antes, solo si la semana sigue sin tema. */
    ELEGIR_TEMA,

    /** El día de estudio, si aún no se ha terminado. */
    DIA_DE_ESTUDIO,

    /** Al día siguiente, si quedó pendiente y todavía es la misma semana. */
    PENDIENTE,
}

/** Un aviso empieza apagado: solo avisa quien lo pide. */
@Serializable
data class AjusteAviso(val activo: Boolean = false, val hora: Int, val minuto: Int = 0)

/** Un aviso concreto: cuándo sale y de qué semana habla. */
data class Aviso(val tipo: TipoAviso, val lunes: LocalDate, val cuando: LocalDateTime)

/** De serie, el día de estudio avisa a media tarde y los otros dos al anochecer. */
fun Cuaderno.ajusteDe(tipo: TipoAviso): AjusteAviso =
    avisos[tipo] ?: AjusteAviso(hora = if (tipo == TipoAviso.DIA_DE_ESTUDIO) 17 else 19)

fun Cuaderno.ajustarAviso(tipo: TipoAviso, cambio: (AjusteAviso) -> AjusteAviso): Cuaderno =
    copy(avisos = avisos + (tipo to cambio(ajusteDe(tipo))))

/** Si el aviso sigue teniendo sentido: está activo y lo que recuerda no se ha hecho. */
fun Cuaderno.procede(tipo: TipoAviso, lunes: LocalDate): Boolean = ajusteDe(tipo).activo && when (tipo) {
    TipoAviso.ELEGIR_TEMA -> deSemana(lunes) == null
    TipoAviso.DIA_DE_ESTUDIO -> !estudiada(lunes)
    TipoAviso.PENDIENTE -> !estudiada(lunes) && fechaDeEstudio(lunes) < lunes.plusDays(6)
}

/** El próximo aviso después de [ahora], o null si no hay ninguno que dar. */
fun Cuaderno.proximoAviso(ahora: LocalDateTime): Aviso? {
    val actual = lunesDe(ahora.toLocalDate())
    return (0L..SEMANAS_VISTA).asSequence()
        .map { actual.plusWeeks(it) }
        .flatMap { lunes -> TipoAviso.entries.filter { procede(it, lunes) }.map { avisoDe(it, lunes) } }
        .filter { it.cuando > ahora }
        .minByOrNull { it.cuando }
}

private fun Cuaderno.avisoDe(tipo: TipoAviso, lunes: LocalDate): Aviso {
    val estudio = fechaDeEstudio(lunes)
    val dia = when (tipo) {
        TipoAviso.ELEGIR_TEMA -> estudio.minusDays(1)
        TipoAviso.DIA_DE_ESTUDIO -> estudio
        TipoAviso.PENDIENTE -> estudio.plusDays(1)
    }
    val ajuste = ajusteDe(tipo)
    return Aviso(tipo, lunes, dia.atTime(ajuste.hora, ajuste.minuto))
}

/** Hasta dónde se mira: más que las diez semanas que enseña el plan. */
private const val SEMANAS_VISTA = 12L
