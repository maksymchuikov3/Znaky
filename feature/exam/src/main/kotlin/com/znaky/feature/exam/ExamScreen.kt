package com.znaky.feature.exam

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.ExamQuestionContent
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.exam.ExamSession
import com.znaky.core.domain.review.SimilarQuestion
import com.znaky.core.model.Question
import com.znaky.core.model.questionsCount
import java.time.LocalDate

@Composable
internal fun ExamScreen(
    onExit: () -> Unit,
    onRetry: () -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
    onNoExam: () -> Unit,
    onSimilar: (SimilarQuestion) -> Unit,
    onOpenVehicle: (kind: String) -> Unit,
    similarResults: Map<String, Boolean>,
    viewModel: ExamViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val review by viewModel.review.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val c = ZnakyTheme.colors
    // Back in the app: the real time is on the screen before an answer can be given.
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        when (val s = state) {
            ExamUiState.Loading -> LoadingBox()
            ExamUiState.NotEnoughQuestions -> {
                LaunchedEffect(Unit) { onNoExam() }
                LoadingBox()
            }
            is ExamUiState.Running ->
                if (s.session.isFinished) {
                    ExamResultContent(
                        s.session, review, onExit, onRetry, onOpenTheory,
                        ReviewActions(onSimilar, onOpenVehicle, bookmarks, viewModel::toggleBookmark, similarResults),
                    )
                } else {
                    RunningExam(s.session, s.remainingSeconds, viewModel::answer, viewModel::goTo, viewModel::abandon)
                }
        }
    }
}

@Composable
internal fun RunningExam(
    session: ExamSession,
    remainingSeconds: Int,
    onAnswer: (String) -> Unit,
    onGoTo: (Int) -> Unit,
    onAbandon: () -> Unit,
) {
    val c = ZnakyTheme.colors
    val question = session.currentQuestion ?: return
    // Reading a long question must not turn the screen off while the time runs.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // Leaving mid-exam ends the attempt, so both the X and the system Back ask first.
    val name = if (session.rules.partial) "тест" else "іспит"
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    BackHandler { confirmExit = true }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Завершити $name?") },
            text = { Text("Спробу буде перервано, і її не можна буде продовжити.") },
            confirmButton = { TextButton(onClick = { confirmExit = false; onAbandon() }) { Text("Завершити") } },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Продовжити $name") } },
        )
    }
    // The choice is only committed with "Відповісти", like in the service-centre software.
    var selected by rememberSaveable(question.id) { mutableStateOf<String?>(null) }
    var showNumbers by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        ExamHeader(session, remainingSeconds, showNumbers, onClose = { confirmExit = true }, onToggleNumbers = { showNumbers = !showNumbers })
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
        val skip = @Composable { m: Modifier -> ZButton("Пропустити", onClick = { onGoTo(nextIndex(session)) }, kind = ButtonKind.Tinted, modifier = m) }
        val answer = @Composable { m: Modifier -> ZButton("Відповісти", onClick = { selected?.let(onAnswer) }, enabled = selected != null, modifier = m) }
        val buttons = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)
        if (nextIndex(session) == session.currentIndex) {
            // Nothing is left to skip to.
            Column(buttons, verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Останнє питання без відповіді", style = ZnakyType.footnote, color = c.textSecondary, textAlign = TextAlign.Center)
                answer(Modifier.fillMaxWidth())
            }
        } else if (LocalDensity.current.fontScale > 1.3f) {
            // With large text the two words do not fit side by side.
            Column(buttons, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                answer(Modifier.fillMaxWidth())
                skip(Modifier.fillMaxWidth())
            }
        } else {
            Row(buttons, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                skip(Modifier.weight(1f))
                answer(Modifier.weight(1f))
            }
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

/** One segment per question: green right, red wrong, blue current, muted while not answered (skipped too). */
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
                item.id in session.answers -> c.success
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
                    .background(if (mistake) c.error else if (answered) c.success else c.surface)
                    .then(if (current) Modifier.border(2.dp, c.link, CircleShape) else Modifier)
                    .clickable(enabled = !answered, role = Role.Button) { onGoTo(i) }
                    .semantics { contentDescription = "Питання ${i + 1}" + if (mistake) ", помилка" else if (answered) ", правильно" else "" },
                contentAlignment = Alignment.Center,
            ) {
                Text("${i + 1}", style = ZnakyType.footnote, color = if (!answered) c.textSecondary else if (c.isDark) c.background else Color.White)
            }
        }
    }
}

/**
 * Result: the ticket (verdict, counts, the 20-answer strip) and the list of questions by group. A tap on a
 * question, or the button of the ticket, opens the review: one question per screen ([ExamReview]).
 */
@Composable
internal fun ExamResultContent(
    session: ExamSession,
    review: ReviewData,
    onExit: () -> Unit,
    onRetry: () -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
    actions: ReviewActions = ReviewActions(),
    today: Long = LocalDate.now().toEpochDay(),
) {
    val c = ZnakyTheme.colors
    val passed = session.isPassed
    // A test covers only a part of the exam: the count is its verdict, never «Складено».
    val test = session.rules.partial
    val verdict = when {
        test -> "${session.correctAnswers} із ${session.questions.size}"
        passed -> "Складено"
        else -> "Не складено"
    }
    val groups = ReviewGroup.entries.associateWith { session.inGroup(it) }
    val mistakes = groups.getValue(ReviewGroup.MISTAKES).size
    val skipped = groups.getValue(ReviewGroup.SKIPPED).size
    val minutes = (session.durationMillis / 60_000).toInt()
    val reason = reasonText(session)
    // Mistakes come first; without them the questions left without an answer.
    val first = if (mistakes > 0) ReviewGroup.MISTAKES else if (skipped > 0) ReviewGroup.SKIPPED else ReviewGroup.ALL
    var group by rememberSaveable { mutableStateOf(first) }
    // The question that is looked through, by its place in [group]; null while the result itself is shown.
    var position by rememberSaveable { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()
    val open: (ReviewGroup, Question) -> Unit = { target, q ->
        group = target
        position = groups.getValue(target).indexOfFirst { it.value.id == q.id }.coerceAtLeast(0)
    }
    position?.let { at ->
        ExamReview(session, group, at, review, actions, today, onPosition = { position = it }, onClose = { position = null }, onOpenTheory = onOpenTheory)
        return
    }
    LazyColumn(
        // The title of the pane is what TalkBack says when the exam gives way to the result.
        Modifier.fillMaxSize().semantics { paneTitle = "$reason. " + if (test) "Правильно $verdict" else "Іспит ${verdict.lowercase()}" },
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "ticket") {
            Column(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp).clip(RoundedCornerShape(24.dp)).background(c.surface).padding(18.dp),
            ) {
                Text(if (test) "ТЕСТ ЗА ПРАВИЛАМИ" else "КВИТОК · ПРОБНИЙ ІСПИТ", style = ZnakyType.caption.copy(letterSpacing = 1.4.sp), color = c.textTertiary)
                Text(
                    verdict,
                    style = ZnakyType.title,
                    color = if (passed) c.success else c.error,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(reason, style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.padding(top = 2.dp))
                if (test) Text(
                    "Цей тест не охоплює лоцію, погоду та першу допомогу", style = ZnakyType.footnote, color = c.textSecondary,
                    modifier = Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.accentTint).padding(horizontal = 12.dp, vertical = 10.dp),
                )
                AnswerStrip(session, Modifier.padding(top = 14.dp)) { q ->
                    val target = ReviewGroup.entries.first { g -> groups.getValue(g).any { it.value.id == q.id } }
                    open(target, q)
                }
                Spacer(Modifier.height(10.dp))
                ResultRow("Правильно", "${session.correctAnswers}", c.success)
                ResultRow("Помилки", "$mistakes", if (mistakes > 0) c.error else c.textPrimary)
                ResultRow("Без відповіді", "$skipped", c.textPrimary)
                ResultRow("Тривалість", if (minutes > 0) "$minutes хв" else "до 1 хв", c.textPrimary, last = true)
                if (first != ReviewGroup.ALL) {
                    ZButton(
                        "Розібрати " + if (mistakes > 0) mistakesCount(mistakes) else questionsCount(skipped),
                        onClick = { group = first; position = 0 },
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    )
                }
            }
        }
        item(key = "filter") {
            ReviewTabs(ReviewGroup.entries.filter { groups.getValue(it).isNotEmpty() }, { groups.getValue(it).size }, group) { group = it }
        }
        groups.getValue(group).forEach { (index, q) ->
            item(key = q.id) { ReviewRow(index + 1, q, session.answers[q.id]) { open(group, q) } }
        }
        item(key = "buttons") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Spacer(Modifier.height(6.dp))
                ZButton(if (test) "Новий тест" else "Новий квиток", onClick = onRetry, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth())
                ZButton("На головну", onClick = onExit, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

internal fun mistakesWord(n: Int): String {
    val mod100 = n % 100
    val mod10 = n % 10
    return when {
        mod100 in 11..14 -> "помилок"
        mod10 == 1 -> "помилка"
        mod10 in 2..4 -> "помилки"
        else -> "помилок"
    }
}

/** 20 numbered cells in question order: green correct, red wrong, muted not answered. A tap opens the question's review. */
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
                            .clickable(role = Role.Button) { onOpen(q) }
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
        if (session.rules.partial) "Потрібно ${session.rules.minCorrectToPass} правильних"
        else if (session.isPassed) "Усі питання пройдено в межах дозволених помилок" else "Забагато помилок"
    ExamSession.FinishReason.TOO_MANY_MISTAKES ->
        "Іспит завершено на ${session.answers.size}-му питанні: допущено більше ${session.rules.maxMistakes} помилок"
    ExamSession.FinishReason.TIME_OUT -> "Час вичерпано"
    ExamSession.FinishReason.ABANDONED, null -> if (session.rules.partial) "Тест завершено достроково" else "Іспит завершено достроково"
}

@Composable
private fun ResultRow(label: String, value: String, tint: Color, last: Boolean = false) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = ZnakyType.callout, color = c.textPrimary, modifier = Modifier.weight(1f))
        Text(value, style = ZnakyType.bodyStrong, color = tint)
    }
    if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(c.separator))
}
