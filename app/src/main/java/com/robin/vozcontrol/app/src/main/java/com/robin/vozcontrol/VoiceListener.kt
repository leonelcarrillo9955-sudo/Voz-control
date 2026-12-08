package com.robin.vozcontrol

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Envuelve SpeechRecognizer. Debe usarse desde el hilo principal.
 * Idioma: es-EC; si el reconocedor no lo soporta, reintenta con es-ES.
 */
class VoiceListener(
    private val context: Context,
    private val callback: Callback
) {
    interface Callback {
        fun onEstado(texto: String)
        fun onParcial(texto: String)
        fun onFinal(texto: String)
    }

    private var recognizer: SpeechRecognizer? = null
    private var idioma = "es-EC"
    private var reintentado = false
    private val main = Handler(Looper.getMainLooper())

    fun start() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            callback.onEstado("No hay reconocimiento de voz disponible (revisa la app de Google)")
            return
        }
        idioma = "es-EC"
        reintentado = false
        escuchar()
    }

    fun destroy() {
        recognizer?.destroy()
        recognizer = null
    }

    private fun escuchar() {
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).also {
            it.setRecognitionListener(listener)
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        recognizer?.startListening(intent)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = callback.onEstado("🎤 Escuchando ($idioma)…")
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() = callback.onEstado("Procesando…")
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.let { callback.onParcial(it) }
        }

        override fun onResults(results: Bundle?) {
            val texto = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            callback.onEstado("Listo")
            if (!texto.isNullOrBlank()) callback.onFinal(texto)
        }

        override fun onError(error: Int) {
            // 12 = idioma no soportado, 13 = idioma no disponible → respaldo es-ES
            if ((error == 12 || error == 13) && !reintentado) {
                reintentado = true
                idioma = "es-ES"
                main.post { escuchar() }
                return
            }
            callback.onEstado(
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No te entendí, intenta otra vez"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No escuché nada"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Falta el permiso de micrófono"
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Problema de red del reconocedor"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Reconocedor ocupado, intenta de nuevo"
                    else -> "Error de voz (código $error)"
                }
            )
        }
    }
}
