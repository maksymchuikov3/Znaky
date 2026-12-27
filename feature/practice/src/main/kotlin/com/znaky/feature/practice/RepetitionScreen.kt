package com.znaky.feature.practice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.Divider
import com.znaky.core.designsystem.component.Group
import com.znaky.core.designsystem.component.HomeBackdrop
import com.znaky.core.designsystem.component.LinearBar
import com.znaky.core.designsystem.component.LinkRow
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.QuietAction
import com.znaky.core.designsystem.component.StudyAction
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.cellText
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.repository.CourseRepository
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.model.questionsCount
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class RepetitionViewModel @Inject constructor(
    progress: ProgressRepository,
    questions: QuestionRepository,
    settings: SettingsRepository,
    courses: CourseRepository,
) : ViewModel() {
    private val today = LocalDate.now()

    private val dueTopics = combine(progress.observeDueForReview(), questions.observeTopics()) { due, topics ->
        val labels = topics.associate { it.id to it.label() }
        questions.getQuestions(due).map { it.topicId to labels[it.topicId].orEmpty() }
    }

    val state: StateFlow<RepetitionState?> = combine(
        progress.observeReviewCards(),
        dueTopics,
        progress.observeMistakes(),
        progress.observeAnswerTimesBefore(today.toEpochDay()),
        combine(settings.licenseCategory, courses.observeBoatCourse()) { category, course -> category to course.progress },
    ) { cards, topics, mistakes, times, (category, lessons) ->
        repetitionState(today, category, cards, topics, mistakes.size, ExamPlanner.pace(times), lessons)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** Where the buttons of «Повторення» lead. */
internal class RepetitionActions(
    /** Starts today's queue: all of it, the first [count] questions, or the ones of one topic. */
    val onStart: (count: Int?, topicId: String?) -> Unit = { _, _ -> },
    val onExtra: () -> Unit = {},
    val onLesson: () -> Unit = {},
    val onCourse: () -> Unit = {},
    val onMistakes: () -> Unit = {},
    /** Every topic of the course, when nothing is left to repeat. */
    val onTopics: () -> Unit = {},
)

/** «Повторення»: one session for today and what comes back over the week (Maks, 2026-12-26). */
@Composable
internal fun RepetitionScreen(onBack: () -> Unit, actions: RepetitionActions, viewModel: RepetitionViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val s = state ?: return LoadingBox()
    val c = ZnakyTheme.colors
    var topicsOpen by rememberSaveable { mutableStateOf(false) }
    val byTopic = topicsOpen && s.topics.isNotEmpty()
    BackHandler(enabled = byTopic) { topicsOpen = false }
    Box(Modifier.fillMaxSize()) {
        HomeBackdrop.Draw(Modifier.matchParentSize())
        key(byTopic) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TopBar(onBack = { if (byTopic) topicsOpen = false else onBack() }) {
                    Column(Modifier.weight(1f)) {
                        Text(if (byTopic) "За темою" else "Повторення", style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                        Text("${s.category.vehicle.label} · ${s.category.vehicle.categories}", style = ZnakyType.footnote, color = c.textSecondary)
                    }
                }
                if (byTopic) RepetitionTopics(s, actions)
                else RepetitionContent(s, actions, onByTopic = { if (s.topics.isEmpty()) actions.onTopics() else topicsOpen = true })
            }
        }
    }
}

@Composable
internal fun RepetitionContent(s: RepetitionState, actions: RepetitionActions, onByTopic: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (s.lessonsOnly) {
            ActionCard("Курс судноводія", "Уроки замість питань", "У курсі немає питань для повторення") { StudyAction("Продовжити курс", actions.onCourse, it) }
            s.lessons?.let { l ->
                Group {
                    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TitleAndValue("Пройдено уроків", "${l.done} із ${l.total}")
                        LinearBar(l.share, Modifier.fillMaxWidth(), color = c.success)
                    }
                }
            }
            return@Column
        }
        when {
            s.due > 0 -> ActionCard("Сьогодні", questionsCount(s.due), s.dueDetail) {
                StudyAction("Почати повторення", { actions.onStart(null, null) }, it)
                if (s.due > SHORT_REVIEW) QuietAction("Лише $SHORT_REVIEW питань", { actions.onStart(SHORT_REVIEW, null) })
            }
            s.isNew -> ActionCard("Сьогодні", "Питань для повторення немає", "Вони з’являться після перших відповідей") { StudyAction("Почати заняття", actions.onLesson, it) }
            else -> ActionCard("Сьогодні", "Усе повторено", s.nextDetail) { QuietAction("Додаткова практика", actions.onExtra, it) }
        }
        if (s.isNew) return@Column
        if (s.week.any { it.questions > 0 }) WeekLoad(s)
        Group {
            if (s.mistakes > 0) {
                LinkRow(DsR.drawable.ph_warning, c.red, c.redTint, "Помилки", "${s.mistakes}", onClick = actions.onMistakes)
                Divider()
            }
            LinkRow(DsR.drawable.ph_list_checks, c.link, c.primaryTint, "За темою", "", onClick = onByTopic)
        }
    }
}

/** Topics with questions due today; a tap starts the ones of that topic. */
@Composable
internal fun RepetitionTopics(s: RepetitionState, actions: RepetitionActions) {
    val c = ZnakyTheme.colors
    Group {
        s.topics.forEachIndexed { i, topic ->
            if (i > 0) Divider()
            LinkRow(DsR.drawable.ph_arrows_clockwise, c.link, c.primaryTint, topic.label, "${topic.questions}") { actions.onStart(null, topic.id) }
        }
    }
}

@Composable
internal fun ActionCard(eyebrow: String, title: String, detail: String?, buttons: @Composable (Modifier) -> Unit) {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(22.dp)).background(c.surface).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(eyebrow, style = ZnakyType.footnote, color = c.link)
        Text(title, style = ZnakyType.title, color = c.textPrimary, modifier = Modifier.semantics { heading() })
        if (detail != null) Text(detail, style = ZnakyType.callout, color = c.textSecondary)
        buttons(Modifier.padding(top = 4.dp))
    }
}

/** The value stands on the right, or under the title when the phone font is large. */
@Composable
internal fun TitleAndValue(title: String, value: String) {
    val c = ZnakyTheme.colors
    val large = LocalDensity.current.fontScale >= 1.3f
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = ZnakyType.headline, color = c.textPrimary)
            if (large) Text(value, style = ZnakyType.footnote, color = c.textSecondary)
        }
        if (!large) Text(value, style = ZnakyType.footnote, color = c.textSecondary)
    }
}

/** Seven bars: today and the next six days. The number in the title counts the days after today. */
@Composable
private fun WeekLoad(s: RepetitionState) {
    val c = ZnakyTheme.colors
    val most = s.week.maxOf { it.questions }.coerceAtLeast(1)
    Group {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TitleAndValue("Найближчі повторення", questionsCount(s.week.drop(1).sumOf { it.questions }))
            Row(Modifier.fillMaxWidth().heightIn(min = 104.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                s.week.forEach { day ->
                    val today = day.date == s.today
                    Column(
                        Modifier.weight(1f).clearAndSetSemantics {
                            contentDescription = "${dayName(day.date, s.today).replaceFirstChar { it.uppercase() }}, ${questionsCount(day.questions)}"
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text("${day.questions}", fontSize = cellText(13), lineHeight = cellText(16), fontWeight = FontWeight.Bold, color = c.textPrimary, maxLines = 1)
                        val color = when {
                            !today -> if (c.isDark) c.primaryTint else Color(0xFFCFDCF6)
                            c.isDark -> Color(0xFFA9ACFF)
                            else -> c.primary
                        }
                        Box(Modifier.fillMaxWidth().height((56f * day.questions / most).coerceAtLeast(3f).dp).clip(RoundedCornerShape(7.dp)).background(color))
                        Text(WeekdaysShort[day.date.dayOfWeek.value - 1], fontSize = cellText(12), lineHeight = cellText(16), fontWeight = FontWeight.SemiBold, color = c.textSecondary, maxLines = 1)
                    }
                }
            }
        }
    }
}
