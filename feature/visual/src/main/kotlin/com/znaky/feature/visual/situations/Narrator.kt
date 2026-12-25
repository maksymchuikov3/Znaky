package com.znaky.feature.visual.situations

import android.content.Context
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
 * Ukrainian voice, [available] stays false and the screen shows the lines as subtitles only.
 */
internal class Narrator(context: Context) {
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

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts ?: return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                val result = engine.setLanguage(Locale.forLanguageTag("uk-UA"))
                available = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { if (utteranceId == current) speaking = true }
                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) { if (utteranceId == current) position = start }
                    override fun onDone(utteranceId: String?) = finish(utteranceId)
                    override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId)
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = finish(utteranceId)
                })
            }
            ready = true
        }
    }

    private fun finish(id: String?) {
        if (id != current) return
        speaking = false
        reading = false
        position = -1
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
        engine.setSpeechRate(1f)
        if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) finish(id)
    }

    fun stop() {
        current = null
        tts?.stop()
        speaking = false
        reading = false
        position = -1
    }

    fun release() {
        tts?.stop()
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
