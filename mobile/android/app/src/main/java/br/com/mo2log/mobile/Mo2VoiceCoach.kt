package br.com.mo2log.mobile

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

/** Voz do Android e bipe reserva. Abaixa a musica durante cada aviso. */
class Mo2VoiceCoach(private val context: Context, private val isRunVoiceEnabled: () -> Boolean) : Mo2TrainingCues {
    private val handler = Handler(Looper.getMainLooper())
    private val audioManager by lazy { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    private val focusListener = AudioManager.OnAudioFocusChangeListener { }
    private val speechAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private var engine: TextToSpeech? = null
    private var focusRequest: AudioFocusRequest? = null
    private var tone: ToneGenerator? = null
    private var restUtteranceId: String? = null
    private val pendingUtterances = mutableSetOf<String>()

    var ready = false
        private set

    fun start() {
        if (engine != null) return
        var created: TextToSpeech? = null
        created = TextToSpeech(context) { status -> handler.post { onEngineStarted(created, status) } }
        engine = created
        created.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) = release(utteranceId)

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = release(utteranceId)

            override fun onError(utteranceId: String?, errorCode: Int) = release(utteranceId)

            override fun onStop(utteranceId: String?, interrupted: Boolean) = release(utteranceId)

            private fun release(utteranceId: String?) {
                utteranceId?.let { id -> handler.post { finishUtterance(id) } }
            }
        })
    }

    private fun onEngineStarted(started: TextToSpeech?, status: Int) {
        // A voz pode ter sido desligada antes de o Android terminar de abri-la.
        if (started == null || started !== engine) return
        val language = if (status == TextToSpeech.SUCCESS) started.setLanguage(Locale("pt", "BR")) else TextToSpeech.LANG_NOT_SUPPORTED
        ready = language != TextToSpeech.LANG_MISSING_DATA && language != TextToSpeech.LANG_NOT_SUPPORTED
        if (!ready) return
        started.setSpeechRate(0.92f)
        started.setPitch(1.0f)
        started.setAudioAttributes(speechAttributes)
    }

    fun stop() {
        engine?.stop()
    }

    fun shutdown() {
        cancelRestAlert()
        handler.removeCallbacksAndMessages(null)
        pendingUtterances.clear()
        releaseFocus()
        engine?.stop()
        engine?.shutdown()
        engine = null
        ready = false
    }

    override fun say(text: String) {
        if (!isRunVoiceEnabled() || !ready) return
        speak(text, "mo2log_run_" + System.currentTimeMillis(), 15_000L)
    }

    override fun restFinished() {
        cancelRestAlert()
        Mo2Haptics.restFinished(context)
        if (ready) {
            val id = "mo2log_rest_" + System.currentTimeMillis()
            restUtteranceId = id
            if (speak("Descanso finalizado. Inicie a próxima série.", id, 7_000L)) return
        }
        playFallbackTone()
    }

    override fun cancelRestAlert() {
        if (restUtteranceId != null) engine?.stop()
        restUtteranceId?.let(pendingUtterances::remove)
        restUtteranceId = null
        tone?.stopTone()
        tone?.release()
        tone = null
        if (pendingUtterances.isEmpty()) releaseFocus()
    }

    private fun speak(text: String, id: String, timeoutMs: Long): Boolean {
        requestFocus()
        pendingUtterances.add(id)
        if (engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) {
            finishUtterance(id)
            return false
        }
        // Se o Android nao avisar o fim da fala, a musica volta mesmo assim.
        handler.postDelayed({ finishUtterance(id) }, timeoutMs)
        return true
    }

    private fun finishUtterance(id: String) {
        pendingUtterances.remove(id)
        if (restUtteranceId == id) restUtteranceId = null
        if (pendingUtterances.isEmpty() && tone == null) releaseFocus()
    }

    private fun requestFocus() {
        if (focusRequest != null) return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(speechAttributes)
            .setAcceptsDelayedFocusGain(false)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener(focusListener, handler)
            .build()
        focusRequest = request
        audioManager.requestAudioFocus(request)
    }

    private fun releaseFocus() {
        focusRequest?.let(audioManager::abandonAudioFocusRequest)
        focusRequest = null
    }

    private fun playFallbackTone() {
        try {
            requestFocus()
            val beep = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            tone = beep
            beep.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
            handler.postDelayed({ if (tone === beep) beep.startTone(ToneGenerator.TONE_PROP_ACK, 520) }, 300L)
            handler.postDelayed({
                if (tone === beep) {
                    beep.release()
                    tone = null
                    if (pendingUtterances.isEmpty()) releaseFocus()
                }
            }, 860L)
        } catch (error: RuntimeException) {
            Log.w("Mo2Voice", "Bipe do descanso indisponivel", error)
            if (pendingUtterances.isEmpty()) releaseFocus()
        }
    }
}
