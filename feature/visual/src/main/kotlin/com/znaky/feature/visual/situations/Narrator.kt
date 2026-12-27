package com.znaky.feature.visual.situations

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * The voice of the breakdown: Android text-to-speech in Ukrainian. When the phone has no
 * Ukrainian voice, [available] stays false and the screen says so.
 *
 * Each line asks for audio focus, so other music gets quieter while it is read. A call, other
 * playback or unplugged headphones stop the voice, and it never comes back by itself.
 */
internal class Narrator(private val context: Context) {
    /** Called before the voice is stopped from outside: a call, other playback, unplugged headphones. */
    var onInterrupted: () -> Unit = {}

    /** The engine gave up on the last line; cleared by the next [say] or [clearFailure]. */
    var failed by mutableStateOf(false)
        private set

    private val audio = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change -> if (change < 0) interrupt() }
        .build()
    private val unplugged = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = interrupt()
    }

    var available by mutableStateOf(false)
        private set

    /** True once the engine has answered, with or without a Ukrainian voice. */
    var ready by mutableStateOf(false)
        private set

    /** True while a line is being spoken. */
    var speaking by mutableStateOf(false)
        private set

    /** True from [say] until the line has been said, stopped or has failed. */
    var reading by mutableStateOf(false)
        private set

    /** The character of the line being said now, or -1 when the engine doesn't report it. */
    var position by mutableStateOf(-1)
        private set

    /** Grows with every line, also when the same one is repeated. */
    var run by mutableIntStateOf(0)
        private set

    /** The line being said; late reports about earlier lines are ignored. */
    @Volatile private var current: String? = null

    private var tts: TextToSpeech? = null
    private var started = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts
            // Without any speech engine the answer comes before the constructor has returned.
            if (engine == null) { ready = true; return@TextToSpeech }
            if (status == TextToSpeech.SUCCESS) {
                started = true
                checkVoice()
                engine.setAudioAttributes(attributes)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { if (utteranceId == current) speaking = true }
                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) { if (utteranceId == current) position = start }
                    override fun onDone(utteranceId: String?) = finish(utteranceId)
                    override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId)
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == current) failed = true
                        finish(utteranceId)
                    }
                })
            }
            ready = true
        }
        context.registerReceiver(unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
    }

    /** Looks for the Ukrainian voice again: it may have been downloaded while the app was in the background. */
    fun checkVoice() {
        val engine = tts ?: return
        if (!started || available) return
        available = engine.setLanguage(Locale.forLanguageTag("uk-UA")) >= TextToSpeech.LANG_AVAILABLE
    }

    /** Opens the voice download of the phone's speech engine, or the speech settings when it has none. */
    fun downloadVoice() {
        val install = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
        val own = tts?.defaultEngine?.let { Intent(install).setPackage(it) }
        for (intent in listOfNotNull(own, install, Intent("com.android.settings.TTS_SETTINGS"))) {
            if (runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
        }
    }

    fun clearFailure() { failed = false }

    private fun interrupt() {
        onInterrupted()
        stop()
    }

    private fun finish(id: String?) {
        if (id != current) return
        speaking = false
        reading = false
        position = -1
        audio.abandonAudioFocusRequest(focus)
    }

    /** Says [text] now; whatever was being said is cut off, so two lines never overlap or queue up. */
    fun say(text: String) {
        val engine = tts ?: return
        if (!available) return
        run++
        val id = "line$run"
        current = id
        speaking = false
        position = -1
        reading = true
        failed = false
        // Refused during a call: treated like one that has just come in.
        if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return interrupt()
        engine.setSpeechRate(1f)
        if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) {
            failed = true
            finish(id)
        }
    }

    fun stop() {
        current = null
        tts?.stop()
        speaking = false
        reading = false
        position = -1
        audio.abandonAudioFocusRequest(focus)
    }

    fun release() {
        stop()
        context.unregisterReceiver(unplugged)
        tts?.shutdown()
        tts = null
    }
}

@Composable
internal fun rememberNarrator(): Narrator {
    val context = LocalContext.current
    val narrator = remember { Narrator(context) }
    DisposableEffect(narrator) { onDispose { narrator.release() } }
    return narrator
}
