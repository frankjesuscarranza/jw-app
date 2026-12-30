package es.frank.jwtablet.reuniones

import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateMapOf
import java.time.DayOfWeek
import java.time.LocalDate

/** Las dos reuniones de la semana, y con qué clave se guarda el día de cada una. */
enum class Reunion(internal val clave: String) { VIDA_Y_MINISTERIO("dia_vida_ministerio"), ATALAYA("dia_atalaya") }

/**
 * Qué día de la semana se reúne cada uno, elegido en Ajustes. Sin elegir, la pestaña Reuniones
 * habla de la semana entera.
 */
object DiasDeReunion {
    private val dias = mutableStateMapOf<Reunion, DayOfWeek>()
    private var prefs: SharedPreferences? = null

    fun preparar(prefs: SharedPreferences) {
        this.prefs = prefs
        dias.clear()
        for (reunion in Reunion.entries) {
            val guardado = prefs.getString(reunion.clave, null)
            DayOfWeek.entries.firstOrNull { it.name == guardado }?.let { dias[reunion] = it }
        }
    }

    fun de(reunion: Reunion): DayOfWeek? = dias[reunion]

    fun elegir(reunion: Reunion, dia: DayOfWeek?) {
        if (dia == null) dias.remove(reunion) else dias[reunion] = dia
        prefs?.edit()?.putString(reunion.clave, dia?.name)?.apply()
    }

    /** La fecha de [reunion] en la semana que empieza en [lunes], si se ha elegido su día. */
    fun fecha(reunion: Reunion, lunes: LocalDate): LocalDate? = dias[reunion]?.let { lunes.with(it) }
}
