package com.baphomet.aplicacionv2.controlador

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.speech.tts.TextToSpeech
import java.util.Locale

class AsistenteIdiomasSistema(private val context: Context) {

    // 1. Verifica si el TTS tiene instalados Coreano y Español
    fun verificarPaquetesTTS(onResultado: (faltaCoreano: Boolean, faltaEspanol: Boolean) -> Unit) {
        var tts: TextToSpeech? = null
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val resKo = tts?.isLanguageAvailable(Locale.KOREAN)
                val resEs = tts?.isLanguageAvailable(Locale("es", "MX"))

                val faltaKo = resKo == TextToSpeech.LANG_MISSING_DATA || resKo == TextToSpeech.LANG_NOT_SUPPORTED
                val faltaEs = resEs == TextToSpeech.LANG_MISSING_DATA || resEs == TextToSpeech.LANG_NOT_SUPPORTED

                onResultado(faltaKo, faltaEs)
            }
            tts?.shutdown()
        }
    }

    // 2. Abre directamente el descargador oficial de voces TTS de Android
    fun abrirDescargaVocesTTS() {
        val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    // 3. Abre los ajustes de idiomas del teclado del sistema
    fun abrirAjustesTeclado() {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }
}