package com.znaky.feature.exam

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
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
import androidx.compose.runtime.remember
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.ExamQuestionContent
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.exam.ExamSession
import com.znaky.core.model.Question
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.znaky.core.designsystem.component.SegmentedControl

@Composable
internal fun ExamScreen(
    onExit: () -> Unit,
    onRetry: () -> Unit,
    onOpenTheory: (section: Int, point: String?) -> Unit,
    viewModel: ExamViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val review by viewModel.review.collectAsStateWithLifecycle()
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
                    ExamResultContent(s.session, review, onExit, onRetry) { onOpenTheory(it.section, it.point) }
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
    var showNumbers by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopBar(onBack = { confirmExit = true }, close = true) {
            Text("${session.currentIndex + 1} / ${session.questions.size} " + if (showNumbers) "▴" else "▾",
                style = ZnakyType.bodyStrong, color = c.onPrimaryTint,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(c.primaryTint)
                    .clickable(role = Role.Button) { showNumbers = !showNumbers }
                    .semantics { contentDescription = "Питання ${session.currentIndex + 1} з ${session.questions.size}. Список питань" }
                    .padding(horizontal = 10.dp, vertical = 12.dp))
            Text("${session.mistakes} ${mistakesWord(session.mistakes)}",
                style = ZnakyType.footnote, color = if (session.mistakes > 0) c.error else c.textSecondary,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                    .semantics { contentDescription = "Помилок ${session.mistakes} з ${session.rules.maxMistakes} дозволених" })
            TimerText(remainingSeconds)
        }
        ExamProgress(session)
        if (showNumbers) QuestionStrip(session) { showNumbers = false; onGoTo(it) }
        androidx.compose.runtime.key(question.id) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExamQuestionContent(question, selected) { selected = it }
            }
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

/** One segment per question: current, answered, red for a mistake, muted while not answered (skipped too). */
@Composable
internal fun ExamProgress(session: ExamSession) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        session.questions.forEachIndexed { index, item ->
            val color = when {
                session.isMistake(item) -> c.error
                index == session.currentIndex -> c.link
                item.id in session.answers -> c.primary.copy(alpha = 0.55f)
                else -> c.separator
            }
            Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(color))
        }
    }
}

private fun ExamSession.isMistake(question: Question): Boolean =
    answers[question.id]?.let { !question.isCorrect(it) } ?: false

@Composable
internal fun QuestionStrip(session: ExamSession, onGoTo: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    val listState = rememberLazyListState()
    LaunchedEffect(session.currentIndex) { listState.animateScrollToItem((session.currentIndex - 3).coerceAtLeast(0)) }
    LazyRow(state = listState, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(session.questions, key = { _, q -> q.id }) { i, q ->
            val answered = q.id in session.answers
            val mistake = session.isMistake(q)
            val current = i == session.currentIndex
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (mistake) c.error else if (answered) c.primary else c.surface)
                    .then(if (current) Modifier.border(2.dp, c.link, CircleShape) else Modifier)
                    .clickable(enabled = !answered, role = Role.Button) { onGoTo(i) }
                    .semantics { contentDescription = "Питання ${i + 1}" + if (mistake) ", помилка" else if (answered) ", є відповідь" else "" },
                contentAlignment = Alignment.Center,
            ) {
                Text("${i + 1}", style = ZnakyType.footnote, color = if (mistake) (if (c.isDark) c.background else Color.White) else if (answered) c.onPrimary else c.textSecondary)
            }
        }
    }
}

/**
 * Result: the ticket (verdict, counts, the 20-answer strip) and variant B of the review — a compact
 * list, «Помилки» or «Усі відповіді», where each row opens into the official explanation.
 */
@Composable
private fun ExamResultContent(
    session: ExamSession,
    review: ReviewData,
    onExit: () -> Unit,
    onRetry: () -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
) {
    val c = ZnakyTheme.colors
    val passed = session.isPassed
    val answered = session.questions.withIndex().filter { (_, q) -> q.id in session.answers }
    val wrong = answered.filter { (_, q) -> !q.isCorrect(session.answers.getValue(q.id)) }
    val minutes = (((session.finishedAtMillis ?: session.startedAtMillis) - session.startedAtMillis) / 60_000).toInt()
    var showAll by rememberSaveable { mutableStateOf(wrong.isEmpty()) }
    // The first mistake is open from the start: its explanation is what the screen is for.
    var open by rememberSaveable { mutableStateOf(wrong.firstOrNull()?.value?.id) }
    val shown = if (showAll) answered else wrong
    val listState = rememberLazyListState()
    // Set by a tap on a numbered cell; handled after the list already holds that row.
    var scrollTo by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(scrollTo) {
        val row = shown.indexOfFirst { (_, q) -> q.id == scrollTo }
        // The ticket and the filter come before the rows.
        if (row >= 0) listState.animateScrollToItem(row + 2)
        scrollTo = null
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "ticket") {
            Column(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp).clip(RoundedCornerShape(24.dp)).background(c.surface).padding(18.dp),
            ) {
                Text("КВИТОК · ПРОБНИЙ ІСПИТ", style = ZnakyType.caption.copy(letterSpacing = 1.4.sp), color = c.textTertiary)
                Text(
                    if (passed) "Складено" else "Не складено",
                    style = ZnakyType.title,
                    color = if (passed) c.success else c.error,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = c.success, fontWeight = FontWeight.Bold)) { append("${session.correctAnswers}") }
                        append(" правильно · ")
                        withStyle(SpanStyle(color = c.error, fontWeight = FontWeight.Bold)) { append("${session.mistakes}") }
                        append(" ${mistakesWord(session.mistakes)} · $minutes хв")
                    },
                    style = ZnakyType.subhead,
                    color = c.textSecondary,
                )
                AnswerStrip(session, Modifier.padding(top = 14.dp)) { q ->
                    if (q.isCorrect(session.answers.getValue(q.id))) showAll = true
                    open = q.id
                    scrollTo = q.id
                }
                Text(reasonText(session), style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textSecondary, modifier = Modifier.padding(top = 10.dp))
            }
        }
        if (answered.isNotEmpty()) {
            item(key = "filter") {
                SegmentedControl(
                    options = listOf("Помилки · ${wrong.size}", "Усі відповіді · ${answered.size}"),
                    selectedIndex = if (showAll) 1 else 0,
                    onSelect = { showAll = it == 1 },
                )
            }
        }
        if (shown.isEmpty() && answered.isNotEmpty()) {
            item(key = "noMistakes") {
                Text("Помилок немає.", style = ZnakyType.subhead, color = c.textSecondary, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
        shown.forEach { (index, q) ->
            item(key = q.id) {
                ReviewRow(
                    number = index + 1,
                    question = q,
                    chosenId = session.answers[q.id],
                    review = review,
                    expanded = open == q.id,
                    onToggle = { open = if (open == q.id) null else q.id },
                    onOpenTheory = onOpenTheory,
                )
            }
        }
        item(key = "buttons") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Spacer(Modifier.height(6.dp))
                ZButton("Новий квиток", onClick = onRetry, modifier = Modifier.fillMaxWidth())
                ZButton("На головну", onClick = onExit, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

private fun mistakesWord(n: Int): String {
    val mod100 = n % 100
    val mod10 = n % 10
    return when {
        mod100 in 11..14 -> "помилок"
        mod10 == 1 -> "помилка"
        mod10 in 2..4 -> "помилки"
        else -> "помилок"
    }
}

/** 20 numbered cells in question order: green correct, red wrong, muted not answered. A tap opens the answer's review. */
@Composable
internal fun AnswerStrip(session: ExamSession, modifier: Modifier = Modifier, onOpen: (Question) -> Unit) {
    val c = ZnakyTheme.colors
    // The cells keep their size, so the number ignores the system font scale instead of being cut off.
    val numberSize = with(LocalDensity.current) { 13.dp.toSp() }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        session.questions.withIndex().chunked(10).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { (index, q) ->
                    val answered = q.id in session.answers
                    val mistake = session.isMistake(q)
                    val status = if (mistake) "помилка" else if (answered) "правильно" else "без відповіді"
                    Box(
                        Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (mistake) c.error else if (answered) c.success else c.surfaceMuted)
                            .clickable(enabled = answered, role = Role.Button) { onOpen(q) }
                            .semantics { contentDescription = "Питання ${index + 1}, $status" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${index + 1}",
                            style = ZnakyType.footnote.copy(fontSize = numberSize, fontFeatureSettings = "tnum"),
                            color = if (!answered) c.textTertiary else if (c.isDark) c.background else Color.White,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                repeat(10 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private fun reasonText(session: ExamSession) = when (session.finishReason) {
    ExamSession.FinishReason.ALL_ANSWERED ->
        if (session.isPassed) "Усі питання пройдено в межах дозволених помилок." else "Забагато помилок."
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
