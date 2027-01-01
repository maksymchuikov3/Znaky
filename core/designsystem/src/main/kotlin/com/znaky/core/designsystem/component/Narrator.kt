package com.znaky.core.designsystem.component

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Reads text aloud with the phone's own Ukrainian (uk-UA) text-to-speech voice.
 * Shared by the reader («Слухати» in the Rules) and the explanations in practice.
 * With [takesFocus] other music gets quieter meanwhile; a call, other playback or unplugged headphones stop the voice.
 */
class Narrator(private val context: Context, private val takesFocus: Boolean = false) {
    var ready by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    /** What is being read now (e.g. a point label or a question id); null when nothing plays. */
    var current by mutableStateOf<String?>(null)
        private set
    /** The phone has no Ukrainian voice (or no speech engine at all). */
    var missing by mutableStateOf(false)
        private set
    /** The mark of the line being read now (e.g. the reader page it is on), or -1. */
    var position by mutableStateOf(-1)
        private set

    private var marks: List<Int> = emptyList()
    private var pending: List<Pair<Int, String>>? = null

    private var tts: TextToSpeech? = null

    private val audio = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change -> if (change < 0) stop() }
        .build()
    private val unplugged = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = stop()
    }

    init {
        if (takesFocus) context.registerReceiver(unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts
            // Without any speech engine the answer comes before the constructor has returned.
            if (engine == null) { missing = true; pending = null; current = null; return@TextToSpeech }
            if (status != TextToSpeech.SUCCESS) { missing = true; pending = null; current = null; return@TextToSpeech }
            val r = engine.setLanguage(Locale.forLanguageTag("uk-UA"))
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                missing = true; pending = null; current = null; return@TextToSpeech
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    val m = if (utteranceId == LAST) marks.lastOrNull() else utteranceId?.removePrefix("p")?.toIntOrNull()?.let { marks.getOrNull(it) }
                    if (m != null) position = m
                }
                override fun onDone(utteranceId: String?) { if (utteranceId == LAST) finish() }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { if (utteranceId == LAST) finish() }
            })
            if (takesFocus) engine.setAudioAttributes(attributes)
            ready = true
            pending?.let { pending = null; start(it) }
        }
    }

    /**
     * Starts reading [chunks], or stops if the same [key] is already playing.
     * Returns false when there is no Ukrainian voice on the phone, so the caller can say so.
     */
    fun toggle(chunks: List<String>, key: String? = null): Boolean {
        if (missing) return false
        if (playing && current == key) { stop(); return true }
        return play(chunks.map { -1 to it }, key)
    }

    /**
     * Starts reading [lines] from the first one (stopping whatever plays). Each line carries a mark (e.g. its reader
     * page) that [position] shows while that line is read. Returns false when there is no Ukrainian voice.
     */
    fun play(lines: List<Pair<Int, String>>, key: String? = null): Boolean {
        if (missing) return false
        current = key
        if (ready) start(lines) else pending = lines
        return true
    }


    private fun start(chunks: List<Pair<Int, String>>) {
        val engine = tts ?: return
        val lines = chunks.filter { it.second.isNotBlank() }.flatMap { (m, t) -> t.chunked(3500).map { m to it } }
        if (lines.isEmpty()) return
        engine.stop()
        // Refused during a call: nothing is said.
        if (takesFocus && audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return finish()
        marks = lines.map { it.first }
        position = marks.first()
        lines.forEachIndexed { i, (_, line) ->
            engine.speak(line, TextToSpeech.QUEUE_ADD, null, if (i == lines.lastIndex) LAST else "p$i")
        }
        playing = true
    }

    fun stop() {
        tts?.stop()
        pending = null
        finish()
    }

    private fun finish() {
        playing = false
        current = null
        position = -1
        if (takesFocus) audio.abandonAudioFocusRequest(focus)
    }

    fun release() {
        stop()
        if (takesFocus) context.unregisterReceiver(unplugged)
        tts?.shutdown()
        tts = null
    }

    private companion object { const val LAST = "last" }
}

@Composable
fun rememberNarrator(takesFocus: Boolean = false): Narrator {
    val context = LocalContext.current
    val narrator = remember { Narrator(context, takesFocus) }
    DisposableEffect(narrator) { onDispose { narrator.release() } }
    return narrator
}

/** Opens the voice download of the phone's speech engine, or the speech settings when it has none. */
internal fun openVoiceDownload(context: Context) {
    for (action in listOf(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA, "com.android.settings.TTS_SETTINGS")) {
        if (runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
    }
}
