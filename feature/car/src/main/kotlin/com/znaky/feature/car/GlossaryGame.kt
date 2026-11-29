package com.znaky.feature.car

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.LinearBar
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.random.Random

/** Rounds in one game of «Вгадай термін». */
internal const val QUIZ_ROUNDS = 10

private val Rose = Color(0xFFE0707E)
private val Good = Color(0xFF3FA36B)
private val Bad = Color(0xFFE0566A)

/** Best score of «Вгадай термін», kept on the phone. */
internal object GlossaryScores {
    private const val FILE = "glossary_game"
    private const val KEY_BEST = "best"

    fun best(context: Context): Int = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(KEY_BEST, 0)

    /** Saves [score] if it beats the record; returns true when it is a new record. */
    fun submit(context: Context, score: Int): Boolean {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (score <= prefs.getInt(KEY_BEST, 0)) return false
        prefs.edit().putInt(KEY_BEST, score).apply()
        return true
    }
}

internal data class QuizRound(val answer: GlossaryTerm, val options: List<String>, val clue: String)

/**
 * Hides the term inside its own explanation, so the clue does not give the answer away:
 * the whole phrase and every longer word of it (by its stem, so Ukrainian endings are covered).
 */
internal fun maskTerm(text: String, term: String): String {
    var out = text.replace(Regex(Regex.escape(term), RegexOption.IGNORE_CASE), "…")
    term.split(' ', '-', '(', ')', ',').map { it.trim() }.filter { it.length >= 5 }.forEach { word ->
        val stem = Regex.escape(word.take(maxOf(4, word.length - 2)))
        out = out.replace(Regex("(?<![\\p{L}])$stem[\\p{L}]*", RegexOption.IGNORE_CASE), "…")
    }
    return out
}

/** Builds a game: terms with clear clues, three wrong options from the same chapter where possible. */
internal fun buildQuiz(chapter: TermCategory?, rounds: Int = QUIZ_ROUNDS, random: Random = Random): List<QuizRound> {
    val pool = GlossaryTerms.filter { (chapter == null || it.category == chapter) && it.text.length >= 30 }
    return pool.shuffled(random).take(rounds).map { answer ->
        val sameChapter = GlossaryTerms.filter { it.category == answer.category && it.term != answer.term }.map { it.term }
        val others = GlossaryTerms.filter { it.category != answer.category }.map { it.term }
        val wrong = (sameChapter.shuffled(random) + others.shuffled(random)).distinct().take(3)
        QuizRound(answer, (wrong + answer.term).shuffled(random), maskTerm(answer.text, answer.term))
    }
}

/** «Вгадай термін»: an explanation with the word hidden and four terms to choose from. */
@Composable
internal fun GlossaryQuizScreen(chapterName: String?, onBack: () -> Unit) {
    val c = ZnakyTheme.colors
    val context = LocalContext.current
    val chapter = chapterName?.let { runCatching { TermCategory.valueOf(it) }.getOrNull() }
    var game by remember { mutableIntStateOf(0) }
    val rounds = remember(game) { buildQuiz(chapter) }
    var index by remember(game) { mutableIntStateOf(0) }
    var picked by remember(game) { mutableStateOf<String?>(null) }
    var score by remember(game) { mutableIntStateOf(0) }
    var streak by remember(game) { mutableIntStateOf(0) }
    val missed = remember(game) { mutableStateListOf<GlossaryTerm>() }
    var record by remember(game) { mutableStateOf(false) }
    val finished = index >= rounds.size

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = onBack, close = true) {
            LinearBar(if (rounds.isEmpty()) 1f else (index + if (picked != null) 1 else 0).toFloat() / rounds.size, Modifier.weight(1f), height = 8.dp)
            Row(
                Modifier.clip(CircleShape).background(Rose.copy(alpha = if (c.isDark) 0.22f else 0.12f)).padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(DsR.drawable.ph_fire), contentDescription = null, tint = Rose, modifier = Modifier.size(16.dp))
                Text("$streak", style = ZnakyType.footnote, color = c.textPrimary, modifier = Modifier.padding(start = 4.dp))
            }
        }
        if (finished) {
            QuizResult(score, rounds.size, record, missed, onAgain = { game++ }, onBack = onBack)
        } else {
            val round = rounds[index]
            val style = round.answer.category.style
            AnimatedContent(
                targetState = index,
                transitionSpec = { (slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(260))) togetherWith (slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(180))) },
                modifier = Modifier.weight(1f),
                label = "quiz",
            ) { shown ->
                val r = rounds[shown]
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("ПИТАННЯ ${shown + 1} З ${rounds.size} · ${r.answer.category.style.short.uppercase(Locale.ROOT)}", style = ZnakyType.caption, color = c.textTertiary, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(r.answer.category.style.soft(c.isDark)).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(painterResource(DsR.drawable.ph_seal_question), contentDescription = null, tint = r.answer.category.style.ink(c.isDark), modifier = Modifier.size(22.dp))
                            Text("Який це термін?", style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                        }
                        Text(r.clue, style = ZnakyType.body, color = c.textPrimary)
                    }
                    r.options.forEach { option ->
                        QuizOption(
                            text = option,
                            state = when {
                                picked == null || shown != index -> OptionState.Idle
                                option == r.answer.term -> OptionState.Right
                                option == picked -> OptionState.Wrong
                                else -> OptionState.Dim
                            },
                            onClick = {
                                if (picked == null && shown == index) {
                                    picked = option
                                    if (option == r.answer.term) {
                                        score++
                                        streak++
                                    } else {
                                        streak = 0
                                        missed += r.answer
                                    }
                                }
                            },
                        )
                    }
                    if (picked != null && shown == index) {
                        Text(
                            if (picked == r.answer.term) "Так! «${r.answer.term}»." else "Правильно: «${r.answer.term}». ${r.answer.text}",
                            style = ZnakyType.subhead,
                            color = if (picked == r.answer.term) Good else c.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            PrimaryButton(
                text = if (index == rounds.size - 1) "Результат" else "Далі",
                color = if (picked == null) c.surfaceMuted else style.hue,
                textColor = if (picked == null) c.textTertiary else Color.White,
                enabled = picked != null,
                modifier = Modifier.padding(16.dp),
            ) {
                picked = null
                index++
                if (index >= rounds.size) record = GlossaryScores.submit(context, score)
            }
        }
    }
}

private enum class OptionState { Idle, Right, Wrong, Dim }

@Composable
private fun QuizOption(text: String, state: OptionState, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    val border by animateColorAsState(
        when (state) {
            OptionState.Right -> Good
            OptionState.Wrong -> Bad
            else -> c.separator
        },
        label = "optionBorder",
    )
    val bg by animateColorAsState(
        when (state) {
            OptionState.Right -> Good.copy(alpha = if (c.isDark) 0.22f else 0.12f)
            OptionState.Wrong -> Bad.copy(alpha = if (c.isDark) 0.22f else 0.10f)
            else -> c.surface
        },
        label = "optionBg",
    )
    val alpha by animateFloatAsState(if (state == OptionState.Dim) 0.55f else 1f, label = "optionAlpha")
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer { this.alpha = alpha }
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(if (state == OptionState.Right || state == OptionState.Wrong) 2.dp else 1.dp, border, RoundedCornerShape(18.dp))
            .clickable(enabled = state == OptionState.Idle, role = Role.Button, onClick = onClick)
            .semantics {
                stateDescription = when (state) {
                    OptionState.Right -> "Правильна відповідь"
                    OptionState.Wrong -> "Помилка"
                    else -> ""
                }
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
        if (state == OptionState.Right) Icon(painterResource(DsR.drawable.ph_check_circle), contentDescription = null, tint = Good, modifier = Modifier.size(22.dp))
        if (state == OptionState.Wrong) Icon(painterResource(DsR.drawable.ph_x), contentDescription = null, tint = Bad, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun QuizResult(score: Int, total: Int, record: Boolean, missed: List<GlossaryTerm>, onAgain: () -> Unit, onBack: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.size(96.dp).clip(CircleShape).background(Rose.copy(alpha = if (c.isDark) 0.22f else 0.12f)), contentAlignment = Alignment.Center) {
                Icon(painterResource(DsR.drawable.ph_trophy), contentDescription = null, tint = Rose, modifier = Modifier.size(52.dp))
            }
            Text("$score з $total", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
            Text(
                when {
                    record -> "Новий рекорд!"
                    score == total -> "Без жодної помилки"
                    score >= total * 7 / 10 -> "Добре знаєш терміни"
                    else -> "Варто ще погортати словник"
                },
                style = ZnakyType.headline,
                color = c.textSecondary,
                textAlign = TextAlign.Center,
            )
            if (missed.isNotEmpty()) {
                Text("ПОВТОРИ ЦІ ТЕРМІНИ", style = ZnakyType.caption, color = c.textTertiary, modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 12.dp))
                missed.forEach { t ->
                    val s = t.category.style
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(painterResource(s.icon), contentDescription = null, tint = s.ink(c.isDark), modifier = Modifier.size(18.dp))
                            Text(t.term, style = ZnakyType.headline, color = c.textPrimary)
                        }
                        Text(t.text, style = ZnakyType.subhead, color = c.textSecondary)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("До словника", c.surfaceMuted, c.textPrimary, true, Modifier.weight(1f), onBack)
            PrimaryButton("Ще раз", Rose, Color.White, true, Modifier.weight(1f), onAgain)
        }
    }
}

@Composable
private fun PrimaryButton(text: String, color: Color, textColor: Color, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(color)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = ZnakyType.headline, color = textColor)
    }
}

/**
 * «Картки»: one term per card. Tap the card to turn it over and read the explanation, then say
 * whether you knew it; the ones you did not know come back at the end.
 */
@Composable
internal fun GlossaryCardsScreen(chapterName: String?, onBack: () -> Unit) {
    val c = ZnakyTheme.colors
    val chapter = chapterName?.let { runCatching { TermCategory.valueOf(it) }.getOrNull() }
    val deck = remember { mutableStateListOf<GlossaryTerm>().apply { addAll(GlossaryTerms.filter { chapter == null || it.category == chapter }.shuffled().take(30)) } }
    var known by rememberSaveable { mutableIntStateOf(0) }
    val pager = rememberPagerState { deck.size }
    val scope = rememberCoroutineScope()
    var flipped by remember { mutableStateOf(setOf<Int>()) }

    fun answer(knew: Boolean) {
        val page = pager.currentPage
        if (knew) known++ else deck += deck[page]
        scope.launch { pager.animateScrollToPage((page + 1).coerceAtMost(deck.size - 1)) }
    }

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        TopBar(onBack = onBack, close = true) {
            LinearBar((pager.currentPage + 1f) / deck.size.coerceAtLeast(1), Modifier.weight(1f), height = 8.dp)
            Text("${pager.currentPage + 1}/${deck.size}", style = ZnakyType.footnote, color = c.textSecondary)
        }
        Text(
            "Знаю: $known · ${chapter?.style?.short ?: "усі розділи"}",
            style = ZnakyType.footnote,
            color = c.textTertiary,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 24.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.weight(1f),
        ) { page ->
            val term = deck[page]
            val turned = page in flipped
            val angle by animateFloatAsState(if (turned) 180f else 0f, tween(420), label = "flip")
            val s = term.category.style
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(vertical = 14.dp)
                    .graphicsLayer {
                        rotationY = angle
                        cameraDistance = 14f * density
                    }
                    .clip(RoundedCornerShape(30.dp))
                    .background(if (angle <= 90f) s.soft(c.isDark) else c.surface)
                    .clickable(role = Role.Button, onClickLabel = if (turned) "Показати термін" else "Показати пояснення") {
                        flipped = if (turned) flipped - page else flipped + page
                    }
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (angle <= 90f) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(72.dp).clip(CircleShape).background(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.75f)), contentAlignment = Alignment.Center) {
                            Icon(painterResource(s.icon), contentDescription = null, tint = s.ink(c.isDark), modifier = Modifier.size(38.dp))
                        }
                        Text(s.short.uppercase(Locale.ROOT), style = ZnakyType.caption, color = s.ink(c.isDark))
                        Text(term.term, style = ZnakyType.title, color = c.textPrimary, textAlign = TextAlign.Center)
                        Text("Торкнись, щоб побачити пояснення", style = ZnakyType.footnote, color = c.textTertiary, textAlign = TextAlign.Center)
                    }
                } else {
                    // The back side is drawn mirrored back so it reads normally after the turn.
                    Column(
                        Modifier.graphicsLayer { rotationY = 180f }.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(term.term, style = ZnakyType.title2, color = s.ink(c.isDark))
                        Text(term.text, style = ZnakyType.body, color = c.textPrimary)
                        if (term.synonyms != null) Text("Також кажуть: ${term.synonyms}", style = ZnakyType.subhead, color = c.textSecondary)
                        Text(term.source, style = ZnakyType.footnote, color = c.textTertiary)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Ще не знаю", Bad.copy(alpha = if (c.isDark) 0.24f else 0.12f), Bad, true, Modifier.weight(1f)) { answer(false) }
            PrimaryButton("Знаю", Good, Color.White, true, Modifier.weight(1f)) { answer(true) }
        }
    }
}
