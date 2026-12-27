package com.znaky.feature.exam

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.znaky.core.designsystem.component.AnswerOption
import com.znaky.core.designsystem.component.ExplanationContent
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.QuestionImage
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.answerState
import com.znaky.core.designsystem.component.shownReason
import com.znaky.core.designsystem.component.ruleLabel
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.model.BOAT_TOPIC_PREFIX
import com.znaky.core.model.AnswerRecord
import com.znaky.core.model.Question
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SimilarUiState(val question: Question? = null, val rules: Map<String, String> = emptyMap(), val selectedId: String? = null)

@HiltViewModel
class SimilarViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val questions: QuestionRepository,
    private val progress: ProgressRepository,
) : ViewModel() {
    private val route = savedState.toRoute<SimilarRoute>()
    private val _state = MutableStateFlow(SimilarUiState())
    val state: StateFlow<SimilarUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val question = questions.getQuestions(listOf(route.questionId)).firstOrNull()
            // The answer given before the system closed the app is not asked for again.
            _state.value = SimilarUiState(question, questions.getRuleClauses(), savedState[SELECTED])
        }
    }

    /** An ordinary training answer: it counts for the repetition, never for the exam. */
    fun answer(answerId: String): Boolean? {
        val s = _state.value
        val question = s.question ?: return null
        if (s.selectedId != null) return null
        _state.update { it.copy(selectedId = answerId) }
        savedState[SELECTED] = answerId
        val correct = question.isCorrect(answerId)
        viewModelScope.launch { progress.recordAnswer(AnswerRecord(question.id, answerId, correct, System.currentTimeMillis())) }
        return correct
    }

    private companion object {
        const val SELECTED = "selected"
    }
}

@Composable
internal fun SimilarScreen(
    ref: String,
    fromExam: Boolean,
    onBack: () -> Unit,
    onAnswered: (Boolean) -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
    onOpenVehicle: (kind: String) -> Unit,
    viewModel: SimilarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SimilarContent(state, ref, fromExam, onBack, { id -> viewModel.answer(id)?.let(onAnswered) }, onOpenTheory, onOpenVehicle)
}

@Composable
internal fun SimilarContent(
    state: SimilarUiState,
    ref: String,
    fromExam: Boolean,
    onBack: () -> Unit,
    onAnswer: (String) -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
    onOpenVehicle: (kind: String) -> Unit,
) {
    val c = ZnakyTheme.colors
    val question = state.question
    val revealed = state.selectedId != null
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Назад", tint = c.link) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Схоже питання", style = ZnakyType.headline, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text(ruleLabel(ref), style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textSecondary, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.size(48.dp))
        }
        if (question == null) {
            LoadingBox()
            return@Column
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            question.imageAsset?.let { QuestionImage(it) }
            Text(question.text, style = ZnakyType.headline.copy(lineHeight = ZnakyType.body.lineHeight), color = c.textPrimary)
            question.answers.forEachIndexed { i, answer ->
                AnswerOption(
                    index = i,
                    text = answer.text,
                    state = answerState(question, answer, state.selectedId, revealed),
                    enabled = !revealed,
                    onClick = { onAnswer(answer.id) },
                    reason = shownReason(question, answer, answerState(question, answer, state.selectedId, revealed)),
                )
            }
            if (revealed) ExplanationContent(
                question, state.rules, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                onOpenVehicle = onOpenVehicle, onOpenTheory = onOpenTheory,
            )
        }
        if (revealed) Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (fromExam) Text(
                if (question.topicId.startsWith(BOAT_TOPIC_PREFIX)) "Результат тесту не змінюється" else "Результат іспиту не змінюється",
                style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textSecondary,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            ZButton(if (fromExam) "Повернутися до розбору" else "Повернутися", onClick = onBack, modifier = Modifier.fillMaxWidth())
        }
    }
}
