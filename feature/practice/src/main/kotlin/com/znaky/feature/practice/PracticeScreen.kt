package com.znaky.feature.practice

import com.znaky.core.designsystem.component.KeyDetailBlock
import com.znaky.core.model.KeyDetails
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.component.AnswerOption
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.CourseButton
import com.znaky.core.designsystem.component.ExplanationContent
import com.znaky.core.designsystem.component.Group
import com.znaky.core.designsystem.component.IosSwitch
import com.znaky.core.designsystem.component.LinearBar
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.Pill
import com.znaky.core.designsystem.component.ProgressRing
import com.znaky.core.designsystem.component.QuestionImage
import com.znaky.core.designsystem.component.QuietAction
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.component.SavedToastHost
import com.znaky.core.designsystem.component.StudyAction
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.answerState
import com.znaky.core.designsystem.component.quietCourseColors
import com.znaky.core.designsystem.component.shownReason
import com.znaky.core.designsystem.component.rememberSavedToastState
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.domain.resume.nextAction
import com.znaky.core.domain.resume.whatOpens
import com.znaky.core.domain.review.SimilarQuestion
import com.znaky.core.model.Question
import com.znaky.core.model.Vehicle
import com.znaky.core.model.pluralForm
import com.znaky.core.model.questionsCount
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

@Composable
internal fun PracticeScreen(
    onBack: () -> Unit,
    onOpenTheory: (RuleTarget) -> Unit = {},
    onOpenVehicle: (kind: String) -> Unit = {},
    onSimilar: (SimilarQuestion) -> Unit = {},
    onNext: (ResumeTarget) -> Unit = {},
    onHome: () -> Unit = {},
    viewModel: PracticeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val c = ZnakyTheme.colors
    val total = state.questions.size
    // The mistake that is gone over, by its place among them; null on the result itself.
    var reviewed by rememberSaveable { mutableStateOf(false) }
    var reviewing by rememberSaveable { mutableStateOf<Int?>(null) }
    val review = reviewing?.takeIf { state.isFinished && it in state.mistakes.indices }
    val question = if (review != null) state.mistakes[review] else state.current
    val toast = rememberSavedToastState()
    BackHandler(enabled = review != null) { reviewing = null }
    Box(Modifier.fillMaxSize().background(c.background)) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Header(
            title = if (review != null) "Розбір помилок" else state.title,
            subtitle = when {
                review != null -> "${review + 1} із ${state.mistakes.size}"
                total == 0 || state.isFinished -> null
                state.isRetry -> "повтор помилок"
                else -> "питання ${state.index + 1} з ${state.goal} · без таймера"
            },
            bookmarked = question != null && question.id in bookmarks,
            showBookmark = question != null && (!state.isFinished || review != null),
            onBack = { if (review != null) reviewing = null else onBack() },
            onBookmark = {
                toast.show(question != null && question.id !in bookmarks)
                question?.let { viewModel.toggleBookmark(it.id) }
            },
        )
        if (total > 0 && !state.isFinished) SegmentedProgress(state.results, state.index, Modifier.padding(horizontal = 16.dp))
        when {
            state.isLoading -> LoadingBox()
            state.isOutdated -> Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Питання оновлено", style = ZnakyType.title2, color = c.textPrimary, textAlign = TextAlign.Center)
                Text("Продовжити попереднє заняття неможливо", style = ZnakyType.body, color = c.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, bottom = 20.dp))
                ZButton("Почати спочатку", onClick = viewModel::restart)
            }
            total == 0 -> Message(emptyText(state.mode))
            state.isFinished && state.mode == PracticeMode.REVIEW -> ReviewFinished(state, LocalDate.now().toEpochDay(), viewModel::more, onBack)
            review != null && question != null -> QuestionPage(
                state.reviewOf(review), question, question.id in bookmarks, {},
                onNext = { if (review == state.mistakes.lastIndex) { reviewed = true; reviewing = null } else reviewing = review + 1 },
                onOpenTheory, {}, modifier = Modifier.weight(1f), onOpenVehicle = onOpenVehicle, onSimilar = onSimilar, scrollToResult = false,
            )
            state.isFinished -> Finished(state, reviewed, onReview = { reviewing = 0 }, onNext, onHome, onBack)
            question != null -> QuestionPage(
                state, question, question.id in bookmarks, viewModel::answer, viewModel::next, onOpenTheory, viewModel::setDoubtful,
                modifier = Modifier.weight(1f), onOpenVehicle = onOpenVehicle, onSimilar = onSimilar,
            )
        }
    }
    SavedToastHost(toast, Modifier.align(Alignment.BottomCenter))
    }
}

private fun emptyText(mode: String) = when (mode) {
    PracticeMode.REVIEW -> "На сьогодні все повторено"
    PracticeMode.MISTAKES -> "Помилок немає"
    PracticeMode.BOOKMARKS -> "Збережених питань поки немає. Зберегти питання можна значком угорі."
    else -> "Тут поки немає питань"
}

@Composable
private fun Header(
    title: String,
    subtitle: String?,
    bookmarked: Boolean,
    showBookmark: Boolean,
    onBack: () -> Unit,
    onBookmark: () -> Unit,
) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Назад", tint = c.link)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = ZnakyType.headline, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textTertiary)
        }
        if (showBookmark) {
            IconButton(onClick = onBookmark) {
                Icon(
                    if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (bookmarked) "Прибрати зі збереженого" else "Зберегти питання",
                    tint = if (bookmarked) c.accent else c.textTertiary,
                )
            }
        } else {
            Spacer(Modifier.size(48.dp))
        }
    }
}

/** One segment per question: green right, red wrong, blue current. Long sessions use one bar. */
@Composable
private fun SegmentedProgress(results: List<Boolean?>, index: Int, modifier: Modifier) {
    val c = ZnakyTheme.colors
    if (results.size > 30) {
        LinearBar((index + 1f) / results.size, modifier.fillMaxWidth(), height = 5.dp)
        return
    }
    Row(modifier.fillMaxWidth().height(5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        results.forEachIndexed { i, r ->
            val color = when {
                r == true -> c.success
                r == false -> c.error
                i == index -> c.primary
                else -> c.surfaceMuted
            }
            Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(color))
        }
    }
}

@Composable
internal fun QuestionPage(
    state: PracticeUiState,
    question: Question,
    bookmarked: Boolean,
    onAnswer: (String) -> Unit,
    onNext: () -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
    onDoubtful: (Boolean) -> Unit,
    modifier: Modifier,
    onOpenVehicle: (kind: String) -> Unit = {},
    onSimilar: (SimilarQuestion) -> Unit = {},
    /** Off when the question is only gone over: it opens from the top. */
    scrollToResult: Boolean = true,
) {
    val c = ZnakyTheme.colors
    val scroll = rememberScrollState()
    LaunchedEffect(state.index) { scroll.scrollTo(0) }
    val detail = remember(question.id) { KeyDetails.of(question.id) }
    var marked by rememberSaveable(question.id) { mutableStateOf(false) }
    // The mark is on the photo, at the top.
    LaunchedEffect(marked) { if (marked) scroll.animateScrollTo(0) }
    var resultTop by remember { mutableIntStateOf(0) }
    val above = with(LocalDensity.current) { 140.dp.roundToPx() }
    LaunchedEffect(state.revealed) {
        if (!state.revealed || !scrollToResult) return@LaunchedEffect
        // Placed only after the first frames; a long quote must not push the next date off the screen.
        repeat(2) { withFrameNanos { } }
        scroll.animateScrollTo(if (state.isTracked) minOf(scroll.maxValue, (resultTop - above).coerceAtLeast(0)) else scroll.maxValue)
    }
    Column(modifier.fillMaxWidth()) {
        Column(
            Modifier.weight(1f).verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val reason = reviewReason(state.cards[question.id])
                if (state.isTracked && (state.isRetry || reason != null)) {
                    ReasonPill(reason ?: ReviewReason.MISTAKE, state.lastMistakes[question.id], state.isRetry)
                } else {
                    state.topicLabels[question.topicId]?.let {
                        Pill(it, Modifier.weight(1f, fill = false), background = c.surfaceMuted, contentColor = c.textSecondary)
                    }
                }
                if (bookmarked) Pill("Збережено", background = c.accentTint, contentColor = c.onAccentTint, icon = Icons.Rounded.Bookmark)
            }
            question.imageAsset?.let { QuestionImage(it, detail = detail.takeIf { marked && state.revealed }) }
            Text(question.text, style = ZnakyType.headline.copy(lineHeight = ZnakyType.body.lineHeight), color = c.textPrimary)
            question.answers.forEachIndexed { i, answer ->
                // After the answer the repetition keeps the right option and the chosen one, so the next date is in sight.
                if (state.isTracked && state.revealed && answer.id != question.correctAnswerId && answer.id != state.selectedAnswerId) return@forEachIndexed
                AnswerOption(
                    index = i,
                    text = answer.text,
                    state = answerState(question, answer, state.selectedAnswerId, state.revealed),
                    enabled = !state.revealed,
                    onClick = { onAnswer(answer.id) },
                    reason = shownReason(question, answer, answerState(question, answer, state.selectedAnswerId, state.revealed)),
                )
            }
            Reveal(state.revealed, Modifier.onPlaced { resultTop = it.positionInParent().y.roundToInt() }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    detail?.let { KeyDetailBlock(it, marked, { marked = !marked }) }
                    if (state.isTracked) NextReview(state, LocalDate.now().toEpochDay(), onDoubtful)
                    // A clause word for word, or the source of the answer when there is none to quote.
                    // The mock exam shows nothing until the end.
                    ExplanationContent(
                        question, state.rules, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        onOpenVehicle = onOpenVehicle, active = state.revealed, onOpenTheory = onOpenTheory,
                    )
                }
            }
        }
        Reveal(state.revealed) {
            // After a mistake the same clause can be checked in another situation right away.
            val similar = state.similar[question.id]?.takeIf { state.results.getOrNull(state.index) == false }
            val next = if (state.index + 1 >= state.questions.size) "Завершити" else "Далі"
            val bar = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)
            if (similar != null && LocalDensity.current.fontScale >= 1.3f) {
                Column(bar, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZButton("Схоже питання", onClick = { onSimilar(similar) }, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth())
                    ZButton(next, onClick = onNext, modifier = Modifier.fillMaxWidth())
                }
            } else {
                Row(bar, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (similar != null) ZButton("Схоже питання", onClick = { onSimilar(similar) }, kind = ButtonKind.Tinted, modifier = Modifier.weight(1f))
                    ZButton(next, onClick = onNext, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Plain (non-scope) AnimatedVisibility, usable from any parent. */
@Composable
private fun Reveal(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(visible = visible, modifier = modifier, enter = fadeIn() + slideInVertically { it / 3 }) { content() }
}

private fun mistakeAgo(millis: Long): String {
    val day = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    val days = ChronoUnit.DAYS.between(day, LocalDate.now()).toInt()
    return when {
        days <= 0 -> "Помилка сьогодні"
        days == 1 -> "Помилка вчора"
        else -> "Помилка ${days} ${daysWord(days)} тому"
    }
}

internal fun daysWord(n: Int): String {
    val mod100 = n % 100
    val mod10 = n % 10
    return when {
        mod100 in 11..14 -> "днів"
        mod10 == 1 -> "день"
        mod10 in 2..4 -> "дні"
        else -> "днів"
    }
}

/** When the question comes back, and the mark for a right answer given without certainty. */
@Composable
internal fun NextReview(state: PracticeUiState, today: Long, onDoubtful: (Boolean) -> Unit) {
    val card = state.cardAfter ?: return
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface)) {
        val label = if (state.comesBack) "Наприкінці заняття" else nextReviewLabel(card.dueEpochDay, today)
        Column(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }.padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            // A large phone font leaves no room for both on one line.
            if (LocalDensity.current.fontScale >= 1.3f) {
                Text("Наступне повторення", style = ZnakyType.callout, color = c.textPrimary)
                Text(label, style = ZnakyType.bodyStrong, color = c.link)
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Наступне повторення", style = ZnakyType.callout, color = c.textPrimary, modifier = Modifier.weight(1f))
                Text(label, style = ZnakyType.bodyStrong, color = c.link)
            }
        }
        if (state.canDoubt(today)) {
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = c.separator)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(state.doubtful, role = Role.Switch, onValueChange = onDoubtful)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Є сумнів у відповіді", style = ZnakyType.callout, color = c.textPrimary, modifier = Modifier.weight(1f))
                IosSwitch(state.doubtful)
            }
        }
    }
}

@Composable
private fun ReasonPill(reason: ReviewReason, mistakeAt: Long?, isRetry: Boolean) {
    val c = ZnakyTheme.colors
    when {
        isRetry -> Pill("Ще одна спроба", background = c.redTint, contentColor = c.red)
        reason == ReviewReason.MISTAKE -> Pill(mistakeAt?.let(::mistakeAgo) ?: "Помилка", background = c.redTint, contentColor = c.red)
        reason == ReviewReason.PLANNED -> Pill("Планове повторення", background = c.sandTint, contentColor = c.sand)
        else -> Pill("Перевірка засвоєного", background = c.successTint, contentColor = c.success)
    }
}

/** The end of a repetition session: the result, what is left for today and when the next one is. */
@Composable
internal fun ReviewFinished(state: PracticeUiState, today: Long, onMore: () -> Unit, onDone: () -> Unit) {
    val left = state.dueLeft
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val detail = when {
            left == null -> null
            left == 0 -> "На сьогодні все повторено"
            else -> "На сьогодні залишилося ${questionsCount(left)}"
        }
        ActionCard("Заняття завершено", "${state.correctCount} із ${state.goal} правильно", detail) {
            if (left != null && left > 0) {
                StudyAction("Ще ${questionsCount(minOf(left, SHORT_REVIEW))}", onMore, it)
                QuietAction("Готово", onDone)
            } else StudyAction("Готово", onDone, it)
        }
        if (state.nextDueDay != null) Group {
            Box(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }.padding(16.dp)) {
                TitleAndValue("Наступне повторення", nextReviewLabel(state.nextDueDay, today))
            }
        }
    }
}

/** The mistake number [at] of the finished session with the answer that was given; nothing is recorded again. */
internal fun PracticeUiState.reviewOf(at: Int): PracticeUiState = mistakes.let { list ->
    PracticeUiState(
        title = title, isLoading = false, questions = list, goal = list.size, index = at,
        // A session kept by an earlier version has no answers: only the right one is marked.
        selectedAnswerId = given[list[at].id].orEmpty(),
        results = List(list.size) { false }, topicLabels = topicLabels, rules = rules, similar = similar,
    )
}

/**
 * The end of a session (Maks, 2026-12-29): the mistakes of this session first, then the next topic. After the test of
 * a section or a topic the course goes on from here; other sessions close.
 */
@Composable
internal fun Finished(
    state: PracticeUiState,
    /** The mistakes were gone over, so the next topic is the main step now. */
    reviewed: Boolean,
    onReview: () -> Unit,
    onNext: (ResumeTarget) -> Unit,
    onHome: () -> Unit,
    onBack: () -> Unit,
) {
    val c = ZnakyTheme.colors
    val mistakes = state.mistakes.size
    Column(Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            ProgressRing(state.correctCount.toFloat() / state.goal.coerceAtLeast(1), size = 160.dp, stroke = 14.dp, color = c.success) {
                Text("${state.correctCount}/${state.goal}", style = ZnakyType.largeTitle, color = c.textPrimary)
            }
            Text(state.after?.title ?: state.title, style = ZnakyType.headline, color = c.textPrimary, textAlign = TextAlign.Center)
            if (mistakes > 0 && !state.inCourse) Text("Помилки додано до повторення", style = ZnakyType.callout, color = c.textSecondary, textAlign = TextAlign.Center)
        }
        val reviewFirst = mistakes > 0 && !reviewed
        val review = @Composable {
            ZButton(
                "Розібрати $mistakes ${pluralForm(mistakes, "помилку", "помилки", "помилок")}", onReview, Modifier.fillMaxWidth(),
                kind = if (reviewFirst) ButtonKind.Primary else ButtonKind.Tinted,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (reviewFirst) review()
            if (state.inCourse) {
                state.after?.next?.let { next ->
                    val detail = next.whatOpens(Vehicle.CAR)
                    if (reviewFirst) CourseButton(next.nextAction, detail, { onNext(next) }, colors = quietCourseColors())
                    else CourseButton(next.nextAction, detail, { onNext(next) })
                }
            } else ZButton("Готово", onBack, Modifier.fillMaxWidth(), kind = if (reviewFirst) ButtonKind.Tinted else ButtonKind.Primary)
            if (mistakes > 0 && reviewed) review()
            if (state.inCourse) Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onHome).heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) { Text("На головну", style = ZnakyType.bodyStrong, color = c.link) }
        }
    }
}

@Composable
private fun Message(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, style = ZnakyType.body, color = ZnakyTheme.colors.textSecondary, textAlign = TextAlign.Center)
    }
}

