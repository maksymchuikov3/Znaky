package com.znaky.feature.learn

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

/** Reads a section of the Rules aloud with the phone's Ukrainian text-to-speech voice. */
internal class SectionNarrator(context: Context) {
    var ready by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    /** What is being read now (e.g. a point label); null when nothing plays. */
    var current by mutableStateOf<String?>(null)
        private set
    /** The phone has no Ukrainian voice. */
    var missing by mutableStateOf(false)
        private set

    private var tts: TextToSpeech? = null
    private var pending: List<String>? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS) { missing = true; return@TextToSpeech }
            val r = engine.setLanguage(Locale.forLanguageTag("uk-UA"))
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) { missing = true; return@TextToSpeech }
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

    fun toggle(chunks: List<String>, key: String? = null) {
        if (playing && current == key) { stop(); return }
        current = key
        if (ready) start(chunks) else pending = chunks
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
internal fun rememberSectionNarrator(): SectionNarrator {
    val context = LocalContext.current
    val narrator = remember { SectionNarrator(context) }
    DisposableEffect(narrator) { onDispose { narrator.release() } }
    return narrator
}

/** The text of a section as speakable lines: title, then every point with its number. */
internal fun PdrSection.spokenLines(): List<String> = buildList {
    add("Розділ $n. $title.")
    intro.forEach { if (it.text.isNotBlank()) add(it.text) }
    points.forEach { p ->
        if (p.excluded) return@forEach
        p.heading?.let { add(it) }
        if (!p.note) add("Пункт ${p.n}.")
        p.blocks.forEach { if (it.text.isNotBlank()) add(it.text) }
    }
}

/** One point as speakable lines. */
internal fun PdrPoint.spokenLines(): List<String> = buildList {
    heading?.let { add(it) }
    if (!note) add("Пункт $n.")
    blocks.forEach { if (it.text.isNotBlank()) add(it.text) }
}
