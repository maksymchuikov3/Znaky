package com.znaky.feature.car

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.znaky.core.art.CourseScenes
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.component.StepBar
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.BoatCourse
import com.znaky.core.domain.repository.CourseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject

// The skipper course (assets/courses/boat.json, built by tools/content/boat_course.py): every card is a clause of the
// official rules word for word, only the titles are ours.

/** One clause: [text] by paragraphs, «…» stands for the skipped ones. */
@Serializable
internal data class WaterQuote(val label: String, val book: String, val section: Int, val point: String, val text: List<String>)

@Serializable
internal data class WaterCard(val title: String, val scene: String? = null, val quotes: List<WaterQuote>)

@Serializable
internal data class WaterLesson(val id: String, val title: String, val icon: String, val cards: List<WaterCard>)

@Serializable
internal data class WaterCourse(val lessons: List<WaterLesson>, val sources: List<CourseSource>)

private val waterJson = Json { ignoreUnknownKeys = true }

internal fun parseWaterCourse(text: String): WaterCourse = waterJson.decodeFromString(WaterCourse.serializer(), text)

@Composable
private fun rememberWaterCourse(): WaterCourse? {
    val context = LocalContext.current
    val course by produceState<WaterCourse?>(null) {
        value = withContext(Dispatchers.IO) {
            context.assets.open("courses/boat.json").bufferedReader().use { parseWaterCourse(it.readText()) }
        }
    }
    return course
}

@HiltViewModel
internal class BoatCourseViewModel @Inject constructor(private val courses: CourseRepository) : ViewModel() {
    val progress: StateFlow<BoatCourse?> = courses.observeBoatCourse().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveCard(lesson: String, card: Int) = courses.saveBoatCard(lesson, card)

    fun finish(lesson: String) = courses.finishBoatLesson(lesson)
}

@Composable
internal fun BoatCourseScreen(onBack: () -> Unit, onOpenLesson: (id: String, card: Int) -> Unit, viewModel: BoatCourseViewModel = hiltViewModel()) {
    val course = rememberWaterCourse() ?: return LoadingBox()
    val progress = viewModel.progress.collectAsStateWithLifecycle().value ?: return LoadingBox()
    BoatLessons(course, progress, onBack, onOpenLesson)
}

/** «Уроки»: the lessons in order with the place in the one left halfway. */
@Composable
internal fun BoatLessons(course: WaterCourse, progress: BoatCourse, onBack: () -> Unit, onOpenLesson: (id: String, card: Int) -> Unit) {
    val c = ZnakyTheme.colors
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "top") { TopBar(onBack = onBack) }
        item(key = "title") {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Уроки", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text("Кожна картка є дослівним пунктом правил", style = ZnakyType.callout, color = c.textSecondary)
            }
        }
        item(key = "lessons") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(22.dp)).background(c.surface)) {
                course.lessons.forEachIndexed { i, lesson ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 62.dp), thickness = 1.dp, color = c.separator)
                    val done = progress.lessons.any { it.id == lesson.id && it.done }
                    val card = if (!done && progress.lastLesson == lesson.id) progress.lastCard else null
                    LessonRow(i + 1, lesson, done, card) { onOpenLesson(lesson.id, card ?: 0) }
                }
            }
        }
        item(key = "note") {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp)).background(c.sandTint).padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text("Повного іспиту поки немає", style = ZnakyType.bodyStrong, color = c.sand)
                Text("Офіційного ключа відповідей ще немає", style = ZnakyType.subhead, color = c.sand)
            }
        }
        item(key = "sources") { Sources(course.sources) }
    }
}

@Composable
private fun LessonRow(number: Int, lesson: WaterLesson, done: Boolean, card: Int?, onOpen: () -> Unit) {
    val c = ZnakyTheme.colors
    val total = lesson.cards.size
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(if (done) c.successTint else c.primaryTint), contentAlignment = Alignment.Center) {
            if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = c.success, modifier = Modifier.size(20.dp))
            else Text("$number", style = ZnakyType.bodyStrong, color = c.link)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(lesson.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text(
                if (done) "Пройдено" else if (card != null) "Картка ${card + 1} з $total" else "$total ${stepsWord(total)}",
                style = ZnakyType.footnote,
                color = if (done) c.success else if (card != null) c.link else c.textTertiary,
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(22.dp))
    }
}

@Composable
internal fun BoatLessonScreen(
    lessonId: String,
    startCard: Int,
    onBack: () -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
    viewModel: BoatCourseViewModel = hiltViewModel(),
) {
    val course = rememberWaterCourse() ?: return LoadingBox()
    val number = course.lessons.indexOfFirst { it.id == lessonId }.coerceAtLeast(0)
    BoatLessonCards(
        number + 1, course.lessons[number], startCard, onBack,
        onCard = { viewModel.saveCard(lessonId, it) },
        onFinish = { viewModel.finish(lessonId); onBack() },
        onOpenTheory = onOpenTheory,
    )
}

@Composable
internal fun BoatLessonCards(
    number: Int,
    lesson: WaterLesson,
    startCard: Int,
    onBack: () -> Unit,
    onCard: (Int) -> Unit,
    onFinish: () -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
) {
    val c = ZnakyTheme.colors
    val total = lesson.cards.size
    var index by rememberSaveable(lesson.id) { mutableIntStateOf(startCard.coerceIn(0, total - 1)) }
    LaunchedEffect(index) { onCard(index) }
    val card = lesson.cards[index]
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = onBack, close = true) {
            Text("Урок $number", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f).padding(start = 4.dp))
            Text("${index + 1} з $total", style = ZnakyType.footnote, color = c.textSecondary, modifier = Modifier.padding(end = 10.dp))
        }
        StepBar(total, index + 1, Modifier.padding(horizontal = 16.dp))
        // Every card starts from its top.
        key(index) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CourseScenes.Kind.of(card.scene)?.let { CourseSceneView(it, Modifier.fillMaxWidth().height(200.dp)) }
                Text(card.title, style = ZnakyType.title, color = c.textPrimary, modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() })
                card.quotes.forEach { WaterQuoteBlock(it, onOpenTheory) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (index > 0) {
                ZButton("", onClick = { index-- }, kind = ButtonKind.Plain, icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Попередня картка", modifier = Modifier.size(56.dp))
            }
            val last = index == total - 1
            ZButton(if (last) "Завершити урок" else "Далі", onClick = { if (last) onFinish() else index++ }, modifier = Modifier.weight(1f))
        }
    }
}

/** A clause word for word with its source and the way to its place in the book. */
@Composable
private fun WaterQuoteBlock(quote: WaterQuote, onOpenTheory: (RuleTarget) -> Unit) {
    val c = ZnakyTheme.colors
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(18.dp)).background(c.surface)) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(c.primary))
        Column(Modifier.weight(1f)) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(quote.label, style = ZnakyType.footnote, color = c.textSecondary)
                quote.text.forEach { Text(it, style = ZnakyType.body, color = if (it == "…") c.textTertiary else c.textPrimary) }
            }
            HorizontalDivider(thickness = 1.dp, color = c.separator)
            Box(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onOpenTheory(RuleTarget(quote.section, quote.point, quote.book)) }
                    .semantics { contentDescription = "Відкрити пункт: ${quote.label}" }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text("Відкрити пункт", style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold), color = c.link)
            }
        }
    }
}
