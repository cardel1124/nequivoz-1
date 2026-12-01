package co.innova.nequivoz

import android.app.Notification
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Escucha las notificaciones de la app de Nequi y las dice en voz alta. */
class NequiListener : NotificationListenerService() {

    private var voz: Speaker? = null
    private val recientes = HashMap<String, Long>()

    override fun onCreate() {
        super.onCreate()
        voz = Speaker(this)
    }

    override fun onDestroy() {
        voz?.cerrar()
        voz = null
        super.onDestroy()
    }

    // Si el sistema nos desconecta, pedimos que nos vuelva a conectar.
    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationListenerService.requestRebind(ComponentName(this, NequiListener::class.java))
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (!sbn.packageName.contains("nequi", ignoreCase = true)) return

        val cfg = Almacen(this)
        if (!cfg.activo) return

        val extras = sbn.notification?.extras ?: return
        val titulo = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val cuerpo = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        val completo = listOf(titulo, cuerpo).filter { it.isNotBlank() }.joinToString("\n")
        if (completo.isBlank()) return

        // Evita decir dos veces la misma notificación si el sistema la repite.
        val ahora = System.currentTimeMillis()
        val iter = recientes.entries.iterator()
        while (iter.hasNext()) {
            if (ahora - iter.next().value > 10_000) iter.remove()
        }
        if (recientes.containsKey(completo)) return
        recientes[completo] = ahora

        val hora = SimpleDateFormat("h:mm a", Locale("es", "CO")).format(Date())
        val resumen = completo.replace("\n", " | ")
        val pago = NequiParser.analizar(completo)

        if (pago != null) {
            val frase = NequiParser.frase(pago, cfg.leerNombre)
            voz?.decir(frase)
            cfg.agregar("$hora ✔ $frase\n   «$resumen»")
        } else if (!cfg.soloIngresos) {
            voz?.decir("Nequi. " + completo.replace("\n", ". "))
            cfg.agregar("$hora 🔊 leída tal cual\n   «$resumen»")
        } else {
            cfg.agregar("$hora ✖ ignorada\n   «$resumen»")
        }
    }
}
