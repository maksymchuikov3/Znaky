package com.znaky.feature.learn

import androidx.compose.foundation.background
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.flow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.znaky.core.designsystem.component.GroupedList
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.ListRow
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.model.Topic
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.combine
import com.znaky.core.model.Vehicle
import com.znaky.core.model.PDR_BOOK
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.resume.ReadingPlace
import com.znaky.core.domain.resume.ResumeStore
import com.znaky.core.domain.resume.otherTopics
import com.znaky.core.domain.resume.byRoadSection
import com.znaky.core.domain.resume.placeOnOpening
import android.content.SharedPreferences
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Ids of the official topics of ПДР sections 1–34: «tr-12», «tr-33-4». */

/** A section test: the section's topics (comma-separated), a title, and how many questions (null = all). */
internal data class SectionTest(val topics: String, val title: String, val count: Int?, val filter: String? = null)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class RulesViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val questions: QuestionRepository,
    private val progress: com.znaky.core.domain.repository.ProgressRepository,
    settings: SettingsRepository,
    private val resume: ResumeStore,
) : ViewModel() {
    /** Saved ids (questions, scenes and reader pages), for the reader's «Зберегти» button. */
    val bookmarks: StateFlow<Set<String>> = progress.observeBookmarks().map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun setBookmarked(id: String, on: Boolean) {
        viewModelScope.launch { progress.setBookmarked(id, on) }
    }

    private val appContext = context
    private val books = mutableMapOf<String, StateFlow<PdrBook?>>()
    private val prefs = context.getSharedPreferences("theory_read", Context.MODE_PRIVATE)
    private val reader = context.getSharedPreferences("reader", Context.MODE_PRIVATE)

    /** The chosen course; cars and motorcycles keep separate reading progress in the same ПДР. */
    val vehicle: StateFlow<Vehicle?> = settings.licenseCategory.map { it.vehicle }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val savedRead = MutableStateFlow(readIds())
    private fun readIds() = prefs.getStringSet("read", emptySet()).orEmpty().toSet()
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> savedRead.value = readIds() }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    override fun onCleared() = prefs.unregisterOnSharedPreferenceChangeListener(listener)

    /** Sections already read in the chosen course, as «pdr-12». */
    val read: StateFlow<Set<String>> = combine(savedRead, vehicle.filterNotNull()) { ids, v ->
        val key = v.readingKey(PDR_BOOK)
        ids.mapNotNull { id ->
            when {
                id.startsWith("$key-") -> PDR_BOOK + id.removePrefix(key)
                // The other course's copy of the ПДР.
                id.substringBeforeLast('-').substringAfterLast(':') == PDR_BOOK -> null
                else -> id
            }
        }.toSet()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun markRead(bookKey: String, section: Int) {
        viewModelScope.launch {
            val id = "${vehicle.filterNotNull().first().readingKey(bookKey)}-$section"
            val ids = readIds()
            if (id !in ids) prefs.edit().putStringSet("read", ids + id).apply()
        }
    }

    /** Home continues from the section opened last. */
    fun rememberSection(bookKey: String, section: Int) {
        viewModelScope.launch {
            reader.edit().putInt("last:${vehicle.filterNotNull().first().readingKey(bookKey)}", section).apply()
        }
    }

    /** The latest write of the place; the next one waits for it. */
    private var writing: Job? = null

    /** A section was opened, nothing is read in it yet. */
    fun openPlace(place: ReadingPlace) = writePlace { v ->
        placeOnOpening(resume.observeReading(v).first(), place)
    }

    /** The reader opens on a page of its own, so the place moves there unless the section is finished. */
    fun openInReader(place: ReadingPlace) = writePlace { v ->
        placeOnOpening(resume.observeReading(v).first(), place)?.let { place }
    }

    /** Reading moved on to this point: home continues from here. */
    fun movePlace(place: ReadingPlace) = writePlace { place }

    private fun writePlace(place: suspend (Vehicle) -> ReadingPlace?) {
        val previous = writing
        writing = viewModelScope.launch {
            previous?.join()
            val v = vehicle.filterNotNull().first()
            place(v)?.let { resume.saveReading(v, it) }
        }
    }

    fun book(key: String): StateFlow<PdrBook?> = books.getOrPut(key) {
        flow { emit(PdrText.load(appContext, key)) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }

    init {
        viewModelScope.launch { runCatching { questions.ensureContentLoaded() } }
    }

    /** How many questions of the given topics cite each point of the rules (lettered parts count for their point). */
    suspend fun questionsPerPoint(topicIds: List<String>): Map<String, Int> {
        val counts = HashMap<String, Int>()
        topicIds.flatMap { questions.getQuestionsForTopic(it) }.forEach { q ->
            q.ruleRefs.map { it.substringBefore(' ') }.distinct().forEach { counts[it] = (counts[it] ?: 0) + 1 }
        }
        return counts
    }

    val allTopics: StateFlow<List<Topic>> = questions.observeTopics().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Sections and other topics whose test was finished. */
    val tested: StateFlow<Set<Int>> = vehicle.filterNotNull().flatMapLatest { resume.observeTested(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /**
     * Official question topics of each ПДР section, for the section test: «33» spans the seven
     * sign groups (33.1 … 33.7), the others have one topic each.
     */
    val topics: StateFlow<Map<Int, List<Topic>>> = questions.observeTopics()
        .map { list -> list.byRoadSection().mapValues { it.value.topics } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
}

@Composable
internal fun RulesScreen(
    bookKey: String,
    moto: Boolean,
    onBack: () -> Unit,
    onOpen: (Int) -> Unit,
    /** Section, point and its position in the section. */
    onOpenPoint: (section: Int, point: String, at: Int) -> Unit = { s, _, _ -> onOpen(s) },
    onOpenSigns: () -> Unit = {},
    onOpenMarkings: () -> Unit = {},
    onOpenOfficer: () -> Unit = {},
    onOpenMedicine: () -> Unit = {},
    onOpenTopic: (String) -> Unit = {},
    onOpenGuide: () -> Unit = {},
    viewModel: RulesViewModel = hiltViewModel(),
) {
    val book by viewModel.book(bookKey).collectAsStateWithLifecycle()
    val pdr = book ?: return LoadingBox()
    val allTopics by viewModel.allTopics.collectAsStateWithLifecycle()
    val others = remember(allTopics) { allTopics.otherTopics() }
    val tested by viewModel.tested.collectAsStateWithLifecycle()
    if (bookKey == PdrText.PDR && !moto) {
        val read by viewModel.read.collectAsStateWithLifecycle()
        val topics by viewModel.topics.collectAsStateWithLifecycle()
        val tests = topics.mapValues { (_, list) -> list.sumOf { it.questionCount } }
        return TheoryScreen(pdr, read, tests, onBack, onOpen, onOpenSigns, onOpenMarkings, onOpenOfficer, onOpenMedicine, others, tested, onOpenTopic, onOpenGuide)
    }
    val read by viewModel.read.collectAsStateWithLifecycle()
    val sectionTopics by viewModel.topics.collectAsStateWithLifecycle()
    val tests = sectionTopics.mapValues { (_, list) -> list.sumOf { it.questionCount } }
    var query by rememberSaveable { mutableStateOf("") }
    val motoPoints = if (moto) pdr.sections.flatMap { s -> s.points.filter { it.moto }.map { s to it } } else emptyList()
    val c = ZnakyTheme.colors
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "top") { TopBar(onBack = onBack) }
        item(key = "title") {
            if (moto) {
                LargeTitle("ПДР для мотоцикліста", subtitle = "Ті самі правила, що й для авто. Пункти, де окремо сказано про мотоцикли й мопеди, позначені «Мото».")
            } else {
                LargeTitle(pdr.title, subtitle = pdr.subtitle)
            }
        }
        if (motoPoints.isNotEmpty()) item(key = "moto") {
            GroupedList(Modifier.padding(horizontal = 16.dp), header = "Окремо про мотоцикли й мопеди · ${motoPoints.size}") {
                motoPoints.forEachIndexed { i, (s, p) ->
                    ListRow(
                        title = if (s.n == 33) "Знак ${p.label}" else "Пункт ${p.label}",
                        subtitle = p.blocks.firstOrNull()?.text?.take(90)?.let { if (it.length == 90) "$it…" else it },
                        showDivider = i > 0,
                        onClick = { onOpenPoint(s.n, p.n, s.points.indexOf(p)) },
                        leading = { MotoBadge() },
                    )
                }
            }
        }
        if (bookKey == PdrText.PDR) {
            item(key = "sectionsHeader") {
                Text(
                    "РОЗДІЛИ ${pdr.sectionNumber(1)}–${pdr.sectionNumber(pdr.sections.size)}",
                    style = ZnakyType.footnote,
                    color = c.textTertiary,
                    modifier = Modifier.padding(horizontal = 22.dp),
                )
            }
            item(key = "search") { SectionSearch(query, onQuery = { query = it }) }
            pdrSections(pdr, query.trim().lowercase(), { "${PdrText.PDR}-${it.n}" in read }, null, tests, onOpen, others, tested, onOpenTopic)
        } else item(key = "list") {
            // Appendices (ПСВВШУ «Д1» … «Д5») get their own group after the numbered sections.
            val (appendices, main) = pdr.sections.partition { it.n.toString() in pdr.sectionLabels }
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                BookSectionGroup(pdr, main, "Розділи ${pdr.sectionNumber(main.first().n)}–${pdr.sectionNumber(main.last().n)}", onOpen)
                if (appendices.isNotEmpty()) BookSectionGroup(pdr, appendices, "Додатки", onOpen)
            }
        }
        item(key = "source") {
            Text(
                "${pdr.source}, ${pdr.edition}.",
                style = ZnakyType.caption,
                color = c.textTertiary,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}

@Composable
private fun BookSectionGroup(pdr: PdrBook, sections: List<PdrSection>, header: String, onOpen: (Int) -> Unit) {
    GroupedList(Modifier.padding(horizontal = 16.dp), header = header) {
        sections.forEachIndexed { i, s ->
            ListRow(
                title = s.title,
                subtitle = pointsLabel(s),
                showDivider = i > 0,
                onClick = { onOpen(s.n) },
                leading = { NumberBadge(pdr.sectionNumber(s.n)) },
            )
        }
    }
}

internal fun pointsLabel(s: PdrSection): String {
    val n = s.pointCount
    if (n == 0) return "Без пунктів, лише пояснення"
    val word = when {
        s.n == 33 -> "знаків і табличок"
        s.n == 34 -> "ліній розмітки"
        n % 10 == 1 && n % 100 != 11 -> "пункт"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "пункти"
        else -> "пунктів"
    }
    return "$n $word"
}

@Composable
internal fun MotoBadge() {
    val c = ZnakyTheme.colors
    Text(
        "Мото",
        style = ZnakyType.caption,
        color = c.onAccentTint,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(c.accentTint).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun NumberBadge(text: String) {
    val c = ZnakyTheme.colors
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(c.tealTint), contentAlignment = Alignment.Center) {
        Text(text, style = ZnakyType.footnote, color = c.teal)
    }
}
