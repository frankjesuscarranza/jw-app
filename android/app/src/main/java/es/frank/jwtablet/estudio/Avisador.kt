package es.frank.jwtablet.estudio

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import es.frank.jwtablet.MainActivity
import es.frank.jwtablet.R
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.ui.T
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Programa y enseña los avisos del estudio. Siempre hay como mucho una alarma, la del
 * próximo aviso: al sonar, al cambiar los estudios o al reiniciar se calcula la siguiente.
 * La alarma no es exacta (puede retrasarse unos minutos), así no pide permisos especiales.
 */
object Avisador {
    private const val CANAL = "estudio"
    private const val TIPO = "tipo"
    private const val LUNES = "lunes"

    /** Marca en la intención que abre la app para que entre en la pestaña Estudio. */
    const val ABRIR_ESTUDIO = "abrir_estudio"

    fun programar(contexto: Context, aviso: Aviso?) {
        val alarmas = contexto.getSystemService(AlarmManager::class.java)
        val intencion = Intent(contexto, ReceptorAvisos::class.java)
        aviso?.let { intencion.putExtra(TIPO, it.tipo.name).putExtra(LUNES, it.lunes.toString()) }
        val pendiente = PendingIntent.getBroadcast(
            contexto, 0, intencion, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (aviso == null) {
            alarmas.cancel(pendiente)
        } else {
            val momento = aviso.cuando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, pendiente)
        }
    }

    /** Si Android deja enseñar avisos de esta app. */
    fun permitido(contexto: Context): Boolean =
        NotificationManagerCompat.from(contexto).areNotificationsEnabled() && conPermiso(contexto)

    private fun conPermiso(contexto: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    internal fun atender(contexto: Context, intencion: Intent) {
        Api.get(contexto) // El idioma de los textos sale de aquí.
        val cuaderno = AlmacenEstudios.get(contexto).cuaderno.value
        val tipo = TipoAviso.entries.find { it.name == intencion.getStringExtra(TIPO) }
        val lunes = intencion.getStringExtra(LUNES)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (tipo != null && lunes != null && cuaderno.procede(tipo, lunes)) ensenar(contexto, cuaderno, tipo, lunes)
        programar(contexto, cuaderno.proximoAviso(LocalDateTime.now()))
    }

    private fun ensenar(contexto: Context, cuaderno: Cuaderno, tipo: TipoAviso, lunes: LocalDate) {
        if (!conPermiso(contexto)) return
        contexto.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CANAL, T.canalAvisos, NotificationManager.IMPORTANCE_DEFAULT)
        )
        val tema = cuaderno.deSemana(lunes)?.tema
        val (titulo, texto) = when (tipo) {
            TipoAviso.ELEGIR_TEMA -> T.avisoElegirTitulo to T.avisoElegirTexto
            TipoAviso.DIA_DE_ESTUDIO -> T.avisoDiaTitulo to (tema ?: T.avisoSinTema)
            TipoAviso.PENDIENTE -> T.avisoPendienteTitulo to (tema ?: T.avisoSinTema)
        }
        val abrir = PendingIntent.getActivity(
            contexto,
            0,
            Intent(contexto, MainActivity::class.java)
                .putExtra(ABRIR_ESTUDIO, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val aviso = NotificationCompat.Builder(contexto, CANAL)
            .setSmallIcon(R.drawable.ic_estudio)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        // Un solo aviso a la vez: el nuevo sustituye al anterior.
        NotificationManagerCompat.from(contexto).notify(1, aviso)
    }
}

/** Recibe la alarma del aviso y los cambios que obligan a volver a programarla. */
class ReceptorAvisos : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Avisador.atender(context.applicationContext, intent)
}
