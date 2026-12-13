package com.znaky.core.designsystem.component

import android.content.Context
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
 */
class Narrator(context: Context) {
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

    private var tts: TextToSpeech? = null
    private var pending: List<String>? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS) { missing = true; pending = null; current = null; return@TextToSpeech }
            val r = engine.setLanguage(Locale.forLanguageTag("uk-UA"))
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                missing = true; pending = null; current = null; return@TextToSpeech
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { if (utteranceId == LAST) { playing = false; current = null } }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { if (utteranceId == LAST) { playing = false; current = null } }
            })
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
        current = key
        if (ready) start(chunks) else pending = chunks
        return true
    }

    private fun start(chunks: List<String>) {
        val engine = tts ?: return
        val lines = chunks.filter { it.isNotBlank() }.flatMap { it.chunked(3500) }
        if (lines.isEmpty()) return
        engine.stop()
        lines.forEachIndexed { i, line ->
            engine.speak(line, TextToSpeech.QUEUE_ADD, null, if (i == lines.lastIndex) LAST else "p$i")
        }
        playing = true
    }

    fun stop() {
        tts?.stop()
        pending = null
        playing = false
        current = null
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private companion object { const val LAST = "last" }
}

@Composable
fun rememberNarrator(): Narrator {
    val context = LocalContext.current
    val narrator = remember { Narrator(context) }
    DisposableEffect(narrator) { onDispose { narrator.release() } }
    return narrator
}
