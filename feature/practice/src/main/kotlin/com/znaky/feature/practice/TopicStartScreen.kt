package com.znaky.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.component.CourseButton
import com.znaky.core.designsystem.component.Group
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.LinkRow
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.model.questionsCount
import com.znaky.core.model.shortTitle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** A topic outside the sections and what is left of it. */
internal data class TopicStartState(
    val title: String,
    /** «Мотоцикл · категорії A і A1» */
    val course: String,
    val total: Int,
    /** Not shown yet. */
    val fresh: Int,
    val mistakes: Int,
)

@HiltViewModel
class TopicStartViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    questions: QuestionRepository,
    progress: ProgressRepository,
    settings: SettingsRepository,
) : ViewModel() {
    private val topicId = savedStateHandle.toRoute<TopicStartRoute>().topicId

    internal val state: StateFlow<TopicStartState?> = flow {
        questions.ensureContentLoaded()
        val title = questions.getTopic(topicId)?.shortTitle.orEmpty()
        val vehicle = settings.licenseCategory.first().vehicle
        val ids = questions.getQuestionsForTopic(topicId).map { it.id }
        emitAll(
            combine(progress.observeReviewCards(), progress.observeMistakes()) { cards, wrong ->
                val shown = cards.mapTo(HashSet()) { it.questionId }
                TopicStartState(
                    title, "${vehicle.title} · ${vehicle.categories.replaceFirstChar(Char::lowercase)}",
                    total = ids.size, fresh = ids.count { it !in shown }, mistakes = ids.count { it in wrong },
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
internal fun TopicStartScreen(
    onBack: () -> Unit,
    /** [TopicFilter], or null for every question. */
    onStart: (filter: String?) -> Unit,
    onTheory: (() -> Unit)?,
    viewModel: TopicStartViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TopicStart(state ?: return LoadingBox(), onBack, onStart, onTheory)
}

@Composable
internal fun TopicStart(s: TopicStartState, onBack: () -> Unit, onStart: (String?) -> Unit, onTheory: (() -> Unit)?) {
    val c = ZnakyTheme.colors
    // Every question comes once until the topic is gone through; the random order of the exam does not change.
    val choices = listOf(
        Choice(TopicFilter.NEW, "Нові питання", if (s.fresh > 0) "${s.fresh} із ${s.total} ще не показано" else "Усі питання вже показано", s.fresh > 0),
        Choice("", "Усі питання", questionsCount(s.total), true),
        Choice(TopicFilter.MISTAKES, "Помилки", if (s.mistakes > 0) questionsCount(s.mistakes) else "Помилок немає", s.mistakes > 0),
    )
    var picked by rememberSaveable { mutableStateOf(TopicFilter.NEW) }
    val chosen = choices.firstOrNull { it.filter == picked && it.enabled } ?: choices.first { it.enabled }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LargeTitle(s.title, subtitle = "${s.course} · ${questionsCount(s.total)}")
            Text("ДОБІРКА", style = ZnakyType.footnote, color = c.textTertiary, modifier = Modifier.padding(horizontal = 22.dp).semantics { heading() })
            Group {
                Column(Modifier.selectableGroup()) {
                    choices.forEachIndexed { i, choice ->
                        if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = c.separator)
                        ChoiceRow(choice, choice == chosen) { picked = choice.filter }
                    }
                }
            }
            if (onTheory != null) Group { LinkRow(R.drawable.ph_book_open_text, c.link, c.primaryTint, "Теорія", "Медицина", onClick = onTheory) }
        }
        CourseButton("Почати", chosen.detailOfStart(s), { onStart(chosen.filter.ifEmpty { null }) }, Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
    }
}

private data class Choice(val filter: String, val title: String, val detail: String, val enabled: Boolean) {
    fun detailOfStart(s: TopicStartState) = questionsCount(when (filter) { TopicFilter.NEW -> s.fresh; TopicFilter.MISTAKES -> s.mistakes; else -> s.total })
}

@Composable
private fun ChoiceRow(choice: Choice, selected: Boolean, onSelect: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().selectable(selected, enabled = choice.enabled, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(choice.title, style = ZnakyType.bodyStrong, color = if (choice.enabled) c.textPrimary else c.textTertiary)
            Text(choice.detail, style = ZnakyType.footnote, color = if (choice.enabled) c.textSecondary else c.textTertiary)
        }
        Box(Modifier.size(24.dp).border(2.dp, if (selected) c.link else c.separator, CircleShape), contentAlignment = Alignment.Center) {
            if (selected) Box(Modifier.size(12.dp).background(c.link, CircleShape))
        }
    }
}
