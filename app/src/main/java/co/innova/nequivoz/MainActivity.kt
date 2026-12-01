package co.innova.nequivoz

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var cfg: Almacen
    private var voz: Speaker? = null
    private lateinit var estado: TextView
    private lateinit var historial: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cfg = Almacen(this)
        voz = Speaker(this)

        val pad = (16 * resources.displayMetrics.density).toInt()
        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        raiz.addView(TextView(this).apply {
            text = "Nequi Voz"
            textSize = 26f
        })
        raiz.addView(TextView(this).apply {
            text = "Te dice en voz alta cuánto y quién te envió plata por Nequi."
            setPadding(0, pad / 2, 0, pad)
        })

        estado = TextView(this).apply {
            textSize = 16f
            setPadding(0, 0, 0, pad)
        }
        raiz.addView(estado)

        raiz.addView(boton("1. Dar acceso a notificaciones") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        })
        raiz.addView(boton("Si Android lo bloquea: abrir info de la app") {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        })
        raiz.addView(boton("2. Evitar que el sistema lo cierre (batería)") {
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:$packageName")
                    )
                )
            } catch (e: Exception) {
                try {
                    startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                } catch (e2: Exception) {
                    // Sin pantalla de batería disponible: no pasa nada.
                }
            }
        })

        raiz.addView(interruptor("Avisar por voz", cfg.activo) { cfg.activo = it })
        raiz.addView(interruptor("Solo ingresos (ignorar pagos y retiros)", cfg.soloIngresos) {
            cfg.soloIngresos = it
        })
        raiz.addView(interruptor("Decir el nombre de quien envía", cfg.leerNombre) {
            cfg.leerNombre = it
        })

        raiz.addView(boton("3. Probar la voz") {
            val ejemplo = NequiParser.analizar("¡Plata recibida!\nJuan Pérez te envió \$50.000")
            if (ejemplo != null) voz?.decir(NequiParser.frase(ejemplo, cfg.leerNombre))
        })

        raiz.addView(TextView(this).apply {
            text = "Últimas notificaciones de Nequi"
            textSize = 18f
            setPadding(0, pad, 0, pad / 2)
        })
        raiz.addView(TextView(this).apply {
            text = "✔ = la dijo en voz alta · ✖ = la ignoró. Si una de plata recibida sale ✖, " +
                "copia ese texto y mándaselo a Claude para ajustar el extractor."
            textSize = 13f
            setPadding(0, 0, 0, pad / 2)
        })
        historial = TextView(this)
        raiz.addView(historial)
        raiz.addView(boton("Borrar historial") {
            cfg.borrarHistorial()
            refrescar()
        })

        setContentView(ScrollView(this).apply { addView(raiz) })
    }

    override fun onResume() {
        super.onResume()
        refrescar()
    }

    override fun onDestroy() {
        voz?.cerrar()
        voz = null
        super.onDestroy()
    }

    private fun refrescar() {
        val habilitados = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        val activo = habilitados?.contains(packageName) == true
        estado.text = if (activo) {
            "✔ Acceso a notificaciones: ACTIVADO"
        } else {
            "✖ Acceso a notificaciones: falta activarlo (botón 1)"
        }
        val h = cfg.historial()
        historial.text = if (h.isEmpty()) {
            "Aún no ha llegado ninguna notificación de Nequi."
        } else {
            h.joinToString("\n\n")
        }
    }

    private fun boton(texto: String, accion: () -> Unit): Button {
        return Button(this).apply {
            text = texto
            isAllCaps = false
            setOnClickListener { accion() }
        }
    }

    private fun interruptor(texto: String, valor: Boolean, cambio: (Boolean) -> Unit): Switch {
        return Switch(this).apply {
            text = texto
            isChecked = valor
            setPadding(0, 16, 0, 16)
            setOnCheckedChangeListener { _, marcado -> cambio(marcado) }
        }
    }
}
