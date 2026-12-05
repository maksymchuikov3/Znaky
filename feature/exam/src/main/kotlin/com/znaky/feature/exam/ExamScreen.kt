package com.znaky.feature.exam

import androidx.compose.foundation.background
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.component.AnswerOption
import com.znaky.core.designsystem.component.AnswerState
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.QuestionContent
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.ZCard
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.exam.ExamSession

@Composable
internal fun ExamScreen(onExit: () -> Unit, onRetry: () -> Unit, viewModel: ExamViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = ZnakyTheme.colors
    Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        when (val s = state) {
            ExamUiState.Loading -> LoadingBox()
            ExamUiState.NotEnoughQuestions -> Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
                Text("Недостатньо питань для іспиту в обраній категорії.", style = ZnakyType.body, color = c.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                ZButton("Назад", onClick = onExit, modifier = Modifier.fillMaxWidth())
            }
            is ExamUiState.Running ->
                if (s.session.isFinished) {
                    ExamResultContent(s.session, onExit, onRetry)
                } else {
                    RunningExam(s.session, s.remainingSeconds, viewModel::answer, viewModel::goTo, viewModel::abandon)
                }
        }
    }
}

@Composable
private fun RunningExam(
    session: ExamSession,
    remainingSeconds: Int,
    onAnswer: (String) -> Unit,
    onGoTo: (Int) -> Unit,
    onAbandon: () -> Unit,
) {
    val c = ZnakyTheme.colors
    val question = session.currentQuestion ?: return
    // Leaving mid-exam ends the attempt, so both the X and the system Back ask first.
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    BackHandler { confirmExit = true }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Завершити іспит?") },
            text = { Text("Спробу буде перервано, і її не можна буде продовжити.") },
            confirmButton = { TextButton(onClick = { confirmExit = false; onAbandon() }) { Text("Завершити") } },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Продовжити іспит") } },
        )
    }
    // The choice is only committed with "Відповісти", like in the service-centre software.
    var selected by rememberSaveable(question.id) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        TopBar(onBack = { confirmExit = true }, close = true) {
            Row(
                Modifier.weight(1f).padding(start = 4.dp).clip(RoundedCornerShape(14.dp)).background(c.surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Питання ${session.currentIndex + 1} / ${session.questions.size}", style = ZnakyType.footnote, color = c.textPrimary, modifier = Modifier.weight(1f))
                TimerText(remainingSeconds)
            }
        }
        MistakeCounter(session.mistakes, session.rules.maxMistakes)
        QuestionStrip(session, onGoTo)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuestionContent(question, selectedAnswerId = selected, revealed = false, onAnswer = { selected = it }, enabled = true)
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ZButton("Пропустити", onClick = { onGoTo(nextIndex(session)) }, kind = ButtonKind.Tinted, modifier = Modifier.weight(1f))
            ZButton("Відповісти", onClick = { selected?.let(onAnswer) }, enabled = selected != null, modifier = Modifier.weight(1f))
        }
    }
}

private fun nextIndex(session: ExamSession): Int {
    val n = session.questions.size
    for (step in 1 until n) {
        val i = (session.currentIndex + step) % n
        if (session.questions[i].id !in session.answers) return i
    }
    return session.currentIndex
}

/** «Помилки: ▢▢▢» — free slots outlined, used ones filled; the last square is the exam-ending one. */
@Composable
private fun MistakeCounter(mistakes: Int, max: Int) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Помилок $mistakes з $max дозволених" },
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Помилки:", style = ZnakyType.footnote, color = c.textSecondary, modifier = Modifier.padding(end = 2.dp))
        repeat(max + 1) { i -> MistakeSquare(used = i < mistakes) }
    }
}

@Composable
private fun TimerText(seconds: Int) {
    val c = ZnakyTheme.colors
    val low = seconds < 5 * 60
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Timer, contentDescription = null, tint = if (low) c.error else c.accent, modifier = Modifier.size(16.dp))
        Text(
            "%d:%02d".format(seconds / 60, seconds % 60),
            style = ZnakyType.footnote.copy(fontFeatureSettings = "tnum"),
            color = if (low) c.error else c.accent,
            modifier = Modifier.padding(start = 4.dp).semantics { contentDescription = "Залишилось ${seconds / 60} хв" },
        )
    }
}

@Composable
private fun QuestionStrip(session: ExamSession, onGoTo: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    val listState = rememberLazyListState()
    LaunchedEffect(session.currentIndex) { listState.animateScrollToItem((session.currentIndex - 3).coerceAtLeast(0)) }
    LazyRow(state = listState, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(session.questions, key = { _, q -> q.id }) { i, q ->
            val answered = q.id in session.answers
            val current = i == session.currentIndex
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (answered) c.primary else c.surface)
                    .then(if (current) Modifier.border(2.dp, c.link, CircleShape) else Modifier)
                    .clickable(enabled = !answered, role = Role.Button) { onGoTo(i) }
                    .semantics { contentDescription = "Питання ${i + 1}" + if (answered) ", є відповідь" else "" },
                contentAlignment = Alignment.Center,
            ) {
                Text("${i + 1}", style = ZnakyType.footnote, color = if (answered) c.onPrimary else c.textSecondary)
            }
        }
    }
}

/** Concept A result: the same ticket, now with the 20-answer strip and a «Склав / Не склав» stamp. */
@Composable
private fun ExamResultContent(session: ExamSession, onExit: () -> Unit, onRetry: () -> Unit) {
    val c = ZnakyTheme.colors
    val passed = session.isPassed
    val wrong = session.questions.withIndex().filter { (_, q) -> session.answers[q.id]?.let { !q.isCorrect(it) } == true }
    val minutes = (((session.finishedAtMillis ?: session.startedAtMillis) - session.startedAtMillis) / 60_000).toInt()
    val stamp = remember { Animatable(1.8f) }
    LaunchedEffect(Unit) { stamp.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f)) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "ticket") {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(24.dp)).background(c.surface)) {
                Column(Modifier.padding(18.dp)) {
                    Text("КВИТОК · ПРОБНИЙ ІСПИТ", style = ZnakyType.caption.copy(letterSpacing = 1.4.sp), color = c.textTertiary)
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Stat("${session.correctAnswers}", "правильно", c.success)
                        Stat("${session.mistakes}", "помилки", c.error)
                        Stat("$minutes хв", "час", c.textPrimary)
                    }
                    AnswerStrip(session, Modifier.padding(top = 16.dp))
                    Text(
                        reasonText(session),
                        style = ZnakyType.subhead,
                        color = c.textSecondary,
                        modifier = Modifier.padding(top = 10.dp, end = 96.dp),
                    )
                }
                Text(
                    if (passed) "СКЛАВ" else "НЕ\nСКЛАВ",
                    style = ZnakyType.headline.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp, lineHeight = 19.sp),
                    color = if (passed) c.success else c.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp)
                        .graphicsLayer { rotationZ = -12f; scaleX = stamp.value; scaleY = stamp.value; alpha = (2f - stamp.value).coerceIn(0f, 1f) }
                        .border(3.dp, if (passed) c.success else c.error, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .semantics { contentDescription = if (passed) "Складено" else "Не складено" },
                )
            }
        }
        if (wrong.isNotEmpty()) {
            item(key = "mistakesTitle") {
                Text("Розбір помилок · ${wrong.size}", style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.padding(top = 6.dp))
            }
            wrong.forEach { (index, q) ->
                item(key = q.id) {
                    ZCard(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ПИТАННЯ ${index + 1}", style = ZnakyType.caption.copy(letterSpacing = 1.sp), color = c.textTertiary)
                            Text(q.text, style = ZnakyType.bodyStrong, color = c.textPrimary)
                            q.answers.forEachIndexed { i, a ->
                                val st = when (a.id) {
                                    q.correctAnswerId -> AnswerState.CORRECT
                                    session.answers[q.id] -> AnswerState.WRONG
                                    else -> null
                                }
                                if (st != null) AnswerOption(i, a.text, st, enabled = false, onClick = {})
                            }
                            q.meaningfulExplanation?.let { Text(it, style = ZnakyType.subhead, color = c.textSecondary) }
                        }
                    }
                }
            }
        }
        item(key = "buttons") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Spacer(Modifier.height(4.dp))
                ZButton("Новий квиток", onClick = onRetry, modifier = Modifier.fillMaxWidth())
                ZButton("На головну", onClick = onExit, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** 20 squares in question order: green correct, red wrong, muted not answered. */
@Composable
private fun AnswerStrip(session: ExamSession, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    Column(modifier.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        session.questions.chunked(10).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { q ->
                    val a = session.answers[q.id]
                    val color = when {
                        a == null -> c.surfaceMuted
                        q.isCorrect(a) -> c.success
                        else -> c.error
                    }
                    Box(Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(5.dp)).background(color))
                }
                repeat(10 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private fun reasonText(session: ExamSession) = when (session.finishReason) {
    ExamSession.FinishReason.ALL_ANSWERED ->
        if (session.isPassed) "Ви відповіли на всі питання в межах дозволених помилок." else "Забагато помилок."
    ExamSession.FinishReason.TOO_MANY_MISTAKES ->
        "Іспит завершено на ${session.answers.size}-му питанні: допущено більше ${session.rules.maxMistakes} помилок."
    ExamSession.FinishReason.TIME_OUT -> "Час вичерпано."
    ExamSession.FinishReason.ABANDONED, null -> "Іспит завершено достроково."
}

@Composable
private fun Stat(value: String, label: String, tint: Color) {
    val c = ZnakyTheme.colors
    Column {
        Text(value, style = ZnakyType.title, color = tint)
        Text(label, style = ZnakyType.footnote, color = c.textSecondary)
    }
}
