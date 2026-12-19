package com.example.triduofit.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class AudioCoachService(context: Context, private val onDuckingChanged: (Boolean) -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var ready = false
    private var sequence = 0L
    private var completion: (() -> Unit)? = null

    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            handler.post {
                val tts = engine ?: return@post
                if (status != TextToSpeech.SUCCESS) return@post
                val local = tts.voices.orEmpty().filter {
                    it.locale.language == Locale.FRENCH.language && !it.isNetworkConnectionRequired &&
                        "notInstalled" !in it.features.orEmpty()
                }.maxByOrNull { it.quality } ?: return@post
                if (tts.setVoice(local) != TextToSpeech.SUCCESS) return@post
                tts.setSpeechRate(0.92f)
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) = Unit
                    override fun onDone(id: String?) = finish(id)
                    @Deprecated("Android callback")
                    override fun onError(id: String?) = finish(id)
                })
                ready = true
            }
        }
    }

    private fun finish(id: String?) {
        handler.post {
            if (id == sequence.toString()) {
                onDuckingChanged(false)
                val callback = completion
                completion = null
                callback?.invoke()
            }
        }
    }

    fun speak(text: String, onDone: (() -> Unit)? = null) {
        val id = (++sequence).toString()
        completion = onDone
        if (!ready || engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) {
            finish(id)
        } else onDuckingChanged(true)
    }

    fun stop() {
        sequence++
        completion = null
        engine?.stop()
        onDuckingChanged(false)
    }

    fun release() {
        stop()
        engine?.shutdown()
        engine = null
    }
}
