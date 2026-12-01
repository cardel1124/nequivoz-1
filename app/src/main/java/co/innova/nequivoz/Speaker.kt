package co.innova.nequivoz

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Envoltorio sencillo del motor de voz de Android, en español. */
class Speaker(contexto: Context) : TextToSpeech.OnInitListener {

    private var listo = false
    private val cola = ArrayList<String>()
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(contexto.applicationContext, this)
    }

    @Synchronized
    override fun onInit(estado: Int) {
        val motor = tts ?: return
        if (estado != TextToSpeech.SUCCESS) return

        var r = motor.setLanguage(Locale("es", "CO"))
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            r = motor.setLanguage(Locale("es"))
        }
        motor.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        motor.setSpeechRate(0.95f)
        listo = true
        for (t in cola) hablar(motor, t)
        cola.clear()
    }

    @Synchronized
    fun decir(texto: String) {
        val motor = tts
        if (listo && motor != null) hablar(motor, texto) else cola.add(texto)
    }

    private fun hablar(motor: TextToSpeech, texto: String) {
        motor.speak(texto, TextToSpeech.QUEUE_ADD, null, "nequi-" + System.nanoTime())
    }

    @Synchronized
    fun cerrar() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        listo = false
    }
}
