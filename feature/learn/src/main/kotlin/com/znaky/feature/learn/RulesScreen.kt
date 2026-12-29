package com.znaky.feature.learn

import com.znaky.core.designsystem.theme.onScrollButton
import com.znaky.core.designsystem.theme.scrollButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import android.content.Context
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import com.znaky.core.model.pluralForm
import com.znaky.core.model.questionsCount
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.flow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.text.withStyle
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.znaky.core.designsystem.component.GroupedList
import com.znaky.core.designsystem.component.CourseButton
import com.znaky.core.designsystem.component.SegmentedControl
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.ListRow
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZCard
import com.znaky.core.designsystem.theme.SignColors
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
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import com.znaky.core.model.Vehicle
import com.znaky.core.model.PDR_BOOK
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.resume.ReadingPlace
import com.znaky.core.domain.resume.ResumeStore
import com.znaky.core.domain.resume.QUICK_TEST
import com.znaky.core.domain.resume.SHORT_TEST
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
    onOpenSigns: () -> Unit = {},
    onOpenMarkings: () -> Unit = {},
    onOpenOfficer: () -> Unit = {},
    onOpenMedicine: () -> Unit = {},
    onOpenTopic: (String) -> Unit = {},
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
        return TheoryScreen(pdr, read, tests, onBack, onOpen, onOpenSigns, onOpenMarkings, onOpenOfficer, onOpenMedicine, others, tested, onOpenTopic)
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
                        onClick = { onOpen(s.n) },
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

@Composable
internal fun RuleSectionScreen(
    section: Int,
    bookKey: String,
    moto: Boolean,
    onBack: () -> Unit,
    onTest: (SectionTest) -> Unit,
    onOpenSign: (group: String, code: String) -> Unit,
    onOpenMarkings: () -> Unit,
    onOpenSection: (Int) -> Unit = {},
    onRead: () -> Unit = {},
    /** The point where reading stopped and its position; empty and -1 open the section from the start. */
    startPoint: String = "",
    startAt: Int = -1,
    /** Only a look: the place where reading stopped stays as it was. */
    peek: Boolean = false,
    viewModel: RulesViewModel = hiltViewModel(),
) {
    val book by viewModel.book(bookKey).collectAsStateWithLifecycle()
    val topics by viewModel.topics.collectAsStateWithLifecycle()
    val s = book?.sections?.firstOrNull { it.n == section } ?: return LoadingBox()
    // ПДР sections map to the official question topics by number; other books have no question bank of their own here.
    val allTopics by viewModel.allTopics.collectAsStateWithLifecycle()
    val sectionTopics = when (bookKey) {
        PdrText.PDR -> topics[s.n].orEmpty()
        // The boat book has seven sections, the question bank eight themes: each section tests the themes it covers.
        PdrText.BOAT -> emptyList() // no official boat questions
        else -> emptyList()
    }
    // Motorcycle questions cite the same points; they join the per-point practice of the moto rules.
    val pointTopics = sectionTopics
    val questionCount = sectionTopics.sumOf { it.questionCount }
    val testTopics = sectionTopics.joinToString(",") { it.id }
    val testTitle = "Тест · розділ ${s.n}"
    val c = ZnakyTheme.colors
    // List row of every point, also for the contents card at the top.
    val rows = remember(s) { s.pointRows(bookKey) }
    val resumeAt = remember(s) { if (startPoint.isEmpty() && startAt < 0) -1 else s.findPoint(startPoint, startAt) }
    val pointGone = startPoint.isNotEmpty() && resumeAt < 0
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = if (resumeAt > 0) rows[resumeAt] else 0)
    val atEnd by remember { derivedStateOf { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index == listState.layoutInfo.totalItemsCount - 1 } }
    LaunchedEffect(atEnd) {
        if (!atEnd) return@LaunchedEffect
        viewModel.markRead(bookKey, s.n)
        // A short section is on the screen as a whole and never scrolls.
        if (!peek) viewModel.movePlace(s.placeOf(bookKey, s.points.lastIndex, asBook = false, finished = true))
    }
    if (!peek) {
        LaunchedEffect(bookKey, s.n) {
            viewModel.rememberSection(bookKey, s.n)
            viewModel.openPlace(s.placeOf(bookKey, 0, asBook = false, finished = false))
        }
        LaunchedEffect(listState, rows) {
            // Every time scrolling stops.
            snapshotFlow { listState.isScrollInProgress }.drop(1).filter { !it }.collect {
                val point = listState.pointOnScreen(rows)
                if (atEnd || point >= 0) viewModel.movePlace(s.placeOf(bookKey, if (point >= 0) point else s.points.lastIndex, asBook = false, finished = atEnd))
            }
        }
    }
    val scope = rememberCoroutineScope()
    val perPoint by produceState(emptyMap<String, Int>(), pointTopics) { value = if (bookKey != PdrText.PDR || pointTopics.isEmpty()) emptyMap() else viewModel.questionsPerPoint(pointTopics.map { it.id }) }
    Box(Modifier.fillMaxSize().background(c.background)) {
        LazyColumn(
            Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
            state = listState,
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // The rows before the points are counted in pointRows.
            item(key = "top") { TopBar(onBack = onBack, backLabel = "Розділ ${book?.sectionNumber(s.n)}") }
            item(key = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LargeTitle(s.title, subtitle = pointsLabel(s))
                    if (pointGone) PointGoneNote(startPoint, book?.sectionNumber(s.n) ?: "${s.n}")
                }
            }
            item(key = "mode") { ReadModeSwitch(onBook = onRead, modifier = Modifier.padding(horizontal = 16.dp)) }
            val contents = s.points.withIndex().filter { !it.value.note && !it.value.excluded }
            if (s.hasContents()) {
                item(key = "toc") {
                    SectionContents(contents.map { it.value }) { k -> scope.launch { listState.animateScrollToItem(rows[contents[k].index]) } }
                }
            }
            if (s.n == 12 && bookKey == PdrText.PDR) item(key = "speed") { SpeedLimits() }
            if (s.intro.isNotEmpty()) item(key = "intro") { Blocks(s.intro, Modifier.padding(horizontal = 20.dp)) }
            s.points.forEachIndexed { i, p ->
                if (p.heading != null) {
                    item(key = "h$i") {
                        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(p.heading, style = ZnakyType.title2, color = c.textPrimary)
                            if (p.headingIntro.isNotEmpty()) Blocks(p.headingIntro)
                        }
                    }
                }
                item(key = "p$i") {
                    when (if (bookKey == PdrText.PDR) s.n else 0) {
                        33 -> {
                            val signs = p.linkedSigns()
                            PointCard(p, signs = signs, moto = moto, current = i == resumeAt, onClick = signs.firstOrNull()?.let { first -> { onOpenSign(first.group, first.code) } })
                        }
                        34 -> PointCard(p, moto = moto, current = i == resumeAt, marking = true, onClick = if (p.note) null else onOpenMarkings)
                        else -> {
                            val n = perPoint[p.n] ?: 0
                            PointCard(p, moto = moto, current = i == resumeAt, questions = n, pictures = bookKey == PdrText.PDR, onQuestions = { onTest(SectionTest(pointTopics.joinToString(",") { it.id }, "Тест · п. ${p.n}", null, "ref:${p.n}")) })
                        }
                    }
                }
            }
            if (s.footnote.isNotEmpty()) item(key = "foot") { Blocks(s.footnote, Modifier.padding(horizontal = 20.dp)) }
            val sections = book?.sections.orEmpty()
            val here = sections.indexOfFirst { it.n == s.n }
            val next = sections.getOrNull(here + 1)
            item(key = "done") {
                SectionDoneCard(
                    number = book?.sectionNumber(s.n) ?: s.n.toString(),
                    questions = questionCount,
                    onTest = { count -> onTest(SectionTest(testTopics, testTitle, count)) },
                )
            }
            item(key = "nav") {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (next != null) NextSectionCard(book?.sectionNumber(next.n) ?: next.n.toString(), next.title, onClick = { onOpenSection(next.n) })
                    Row(
                        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onBack).padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, tint = ZnakyTheme.colors.link, modifier = Modifier.size(18.dp))
                        Text("До всіх розділів", style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold), color = ZnakyTheme.colors.link)
                    }
                }
            }
        }
        ScrollArrows(listState, Modifier.align(Alignment.BottomEnd))
    }
}

/** The point where reading stopped is no longer in the rules after an update. */
@Composable
private fun PointGoneNote(point: String, section: String) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp)).background(c.primaryTint)
            .padding(horizontal = 16.dp, vertical = 12.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Rounded.Sync, contentDescription = null, tint = c.link, modifier = Modifier.size(22.dp))
        Column {
            Text("Пункт $point оновлено", style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text("Відкрито початок розділу $section", style = ZnakyType.footnote, color = c.textSecondary)
        }
    }
}

/** «У цьому розділі»: the points with their first words; a tap scrolls to the point. */
@Composable
private fun SectionContents(points: List<PdrPoint>, onJump: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shown = if (expanded || points.size <= 6) points else points.take(5)
    ZCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), radius = 20.dp) {
        Text("У ЦЬОМУ РОЗДІЛІ", style = ZnakyType.footnote, color = c.textTertiary)
        Spacer(Modifier.height(6.dp))
        shown.forEachIndexed { k, p ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) { onJump(k) }.padding(vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    p.label,
                    style = ZnakyType.caption,
                    color = c.teal,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(c.tealTint).padding(horizontal = 8.dp, vertical = 3.dp),
                )
                Text(
                    // The whole first sentence, wrapped onto as many lines as it needs.
                    p.heading ?: p.blocks.firstOrNull { it.text.isNotBlank() }?.text.orEmpty().let { t ->
                        t.substringBefore(". ").let { first -> if (first.length < t.length) "$first." else first }
                    },
                    style = ZnakyType.subhead,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (points.size > 6) {
            Text(
                if (expanded) "Сховати" else "Усі ${points.size} ${pluralForm(points.size, "пункт", "пункти", "пунктів")}",
                style = ZnakyType.footnote,
                color = c.link,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { expanded = !expanded }.padding(vertical = 8.dp, horizontal = 2.dp),
            )
        }
    }
}

/** Questions in a short section test. */

/**
 * End of a section (variant A «Картка завершення»): a ring with the section number, «Розділ прочитано»,
 * then how many questions to take (5, 10 or all) and «Закріпити тему». Mistakes still go to «Повторення».
 */
@Composable
private fun SectionDoneCard(number: String, questions: Int, onTest: (count: Int?) -> Unit) {
    val c = ZnakyTheme.colors
    // The whole section last; a short one is always taken as a whole.
    val sizes = listOf(QUICK_TEST, SHORT_TEST).filter { it < questions } + questions
    var picked by rememberSaveable { mutableStateOf(0) }
    ZCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), radius = 22.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(76.dp).semantics { contentDescription = "Розділ $number прочитано" }, contentAlignment = Alignment.Center) {
                val track = c.primaryTint
                val ring = c.primary
                Canvas(Modifier.fillMaxSize()) {
                    val w = 6.dp.toPx()
                    val inset = w / 2
                    val arc = Size(size.width - w, size.height - w)
                    drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(w))
                    drawArc(ring, -90f, 360f, false, Offset(inset, inset), arc, style = Stroke(w, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(number, style = ZnakyType.title2, color = c.textPrimary)
                    Text("розділ", style = ZnakyType.caption, color = c.textTertiary)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Розділ прочитано", style = ZnakyType.headline, color = c.textPrimary)
            if (questions > 0) {
                Text(
                    "Закріплення: ${questionsCount(questions)} лише з цього розділу",
                    style = ZnakyType.footnote,
                    color = c.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(Modifier.height(14.dp))
                if (sizes.size > 1) {
                    Text("СКІЛЬКИ ПИТАНЬ", style = ZnakyType.footnote, color = c.textTertiary, modifier = Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 6.dp))
                    SegmentedControl(sizes.map { "$it" }, picked, { picked = it }, Modifier.semantics { contentDescription = "Скільки питань" })
                    Spacer(Modifier.height(10.dp))
                }
                val size = sizes[picked.coerceIn(sizes.indices)]
                CourseButton("Закріпити тему", questionsCount(size), { onTest(size.takeIf { it < questions }) })
                Row(
                    Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(14.dp))
                    Text("Помилки потраплять у «Повторення»", style = ZnakyType.footnote, color = c.textTertiary)
                }
            }
        }
    }
}

/** «Далі · розділ N»: the next section as a card with its title and a round arrow. */
@Composable
private fun NextSectionCard(number: String, title: String, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    ZCard(Modifier.fillMaxWidth(), radius = 22.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Далі · розділ $number", style = ZnakyType.footnote, color = c.textSecondary)
                Text(title, style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold), color = c.textPrimary)
            }
            Box(Modifier.size(52.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(22.dp))
            }
        }
    }
}

private fun pointsLabel(s: PdrSection): String {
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
private fun MotoBadge() {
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

@Composable
private fun PointCard(p: PdrPoint, signs: List<RoadSignInfo> = emptyList(), moto: Boolean = false, questions: Int = 0, onQuestions: () -> Unit = {}, pictures: Boolean = false, marking: Boolean = false, current: Boolean = false, onClick: (() -> Unit)? = null) {
    val c = ZnakyTheme.colors
    // [current]: reading stopped here last time.
    val frame = if (current) Modifier.border(2.dp, c.primary, RoundedCornerShape(18.dp)) else Modifier
    ZCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp).then(frame), radius = 18.dp, onClick = onClick) {
        if (signs.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                signs.take(4).forEach { RoadSign(it.code, "${it.code} ${it.name}", Modifier.size(56.dp)) }
                if (signs.size > 4) {
                    Text("+${signs.size - 4}", style = ZnakyType.footnote, color = c.textTertiary, modifier = Modifier.align(Alignment.CenterVertically))
                }
            }
        }
        if (!p.note) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    p.label,
                    style = ZnakyType.caption,
                    color = if (p.excluded) c.textTertiary else c.teal,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (p.excluded) c.surfaceMuted else c.tealTint).padding(horizontal = 8.dp, vertical = 3.dp),
                )
                if (!p.excluded) {
                    val tone = p.tone()
                    if (tone != null) Row(
                        Modifier.clip(RoundedCornerShape(8.dp)).background(tone.tint(c)).padding(horizontal = 6.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(tone.icon, contentDescription = null, tint = tone.ink(c), modifier = Modifier.size(14.dp))
                        Text(tone.label, style = ZnakyType.caption, color = tone.ink(c))
                    }
                }
                if (p.excluded) Text("Виключено з ПДР", style = ZnakyType.caption, color = c.textTertiary)
                if (moto && p.moto) MotoBadge()
            }
            Spacer(Modifier.height(8.dp))
        }
        if (p.excluded) {
            // An excluded point keeps its number in the Rules; we say what happened to it instead of an empty line.
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.sandTint).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                p.blocks.forEach { Text(it.text, style = ZnakyType.subhead, color = c.textSecondary) }
            }
        } else {
            Blocks(p.blocks)
            if (pictures) PointPictures(p.n, c.isDark, c.textSecondary, Modifier.padding(top = 12.dp))
            if (marking) SignMarkingPicture(34, p, c.isDark, c.textSecondary, Modifier.padding(top = 12.dp))
        }
        if (questions > 0 && !p.excluded) {
            Row(
                Modifier
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.primaryTint)
                    .clickable(role = Role.Button, onClick = onQuestions)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Quiz, contentDescription = null, tint = c.onPrimaryTint, modifier = Modifier.size(16.dp))
                Text("$questions ${if (questions % 10 == 1 && questions % 100 != 11) "питання" else if (questions % 10 in 2..4 && questions % 100 !in 12..14) "питання" else "питань"} з цього пункту", style = ZnakyType.footnote, color = c.onPrimaryTint)
            }
        }
    }
}

@Composable
private fun Blocks(blocks: List<PdrBlock>, modifier: Modifier = Modifier, dim: Boolean = false) {
    val c = ZnakyTheme.colors
    val text = if (dim) c.textTertiary else c.textPrimary
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { b ->
            when (b.t) {
                "li" -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        b.mark.orEmpty().trimEnd(')'),
                        style = ZnakyType.caption,
                        color = c.teal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 2.dp).defaultMinSize(minWidth = 26.dp).clip(CircleShape).background(c.tealTint).padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                    Text(emphasize(b.text), style = ZnakyType.body, color = text, modifier = Modifier.weight(1f))
                }
                "note" -> Text(
                    b.text,
                    style = ZnakyType.subhead,
                    color = c.textSecondary,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.sandTint).padding(12.dp),
                )
                "table" -> PdrTable(b.rows)
                "img" -> b.src?.let { DocumentPicture(it, b.w, b.h, b.text) }
                else -> Text(emphasize(b.text), style = ZnakyType.body, color = text)
            }
        }
    }
}

/** What a point is about, for the small badge by its number: a duty, a ban or a permission. */
private enum class Tone(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    MUST("Обов’язок", Icons.Rounded.Info),
    BAN("Заборона", Icons.Rounded.Block),
    MAY("Дозвіл", Icons.Rounded.CheckCircle);

    fun tint(c: com.znaky.core.designsystem.theme.ZnakyColors) = when (this) { MUST -> c.primaryTint; BAN -> c.redTint; MAY -> c.successTint }
    fun ink(c: com.znaky.core.designsystem.theme.ZnakyColors) = when (this) { MUST -> c.onPrimaryTint; BAN -> c.red; MAY -> c.success }
}

private val BanWords = Regex("забороня|заборон|не дозволя|не можна|не повинен|не повинні|не має права", RegexOption.IGNORE_CASE)
private val MayWords = Regex("дозволя|може |можуть |має право|мають право", RegexOption.IGNORE_CASE)
private val MustWords = Regex("зобов['’]яз|повинен|повинні|повинна", RegexOption.IGNORE_CASE)

private fun PdrPoint.tone(): Tone? {
    val first = blocks.firstOrNull { it.text.isNotBlank() }?.text ?: return null
    val all = blocks.joinToString(" ") { it.text }
    return when {
        BanWords.containsMatchIn(first) -> Tone.BAN
        MustWords.containsMatchIn(first) -> Tone.MUST
        MayWords.containsMatchIn(first) -> Tone.MAY
        BanWords.containsMatchIn(all) && !MustWords.containsMatchIn(all) -> Tone.BAN
        else -> null
    }
}

private val Emphasis = Regex("(зобов['’]яз\\p{L}*|повинн\\p{L}*|забороня\\p{L}*|заборон\\p{L}*|не дозволя\\p{L}*|дозволя\\p{L}*)|(\\d+(?:[,.]\\d+)?\\s?(?:км/год|км|м|хв|с|год|т|кг)\\b)", RegexOption.IGNORE_CASE)

/** Key words of the Rules in bold and the numbers with units in bold; the text itself is not changed. */
@Composable
private fun emphasize(text: String): androidx.compose.ui.text.AnnotatedString {
    val c = ZnakyTheme.colors
    return androidx.compose.ui.text.buildAnnotatedString {
        var last = 0
        for (m in Emphasis.findAll(text)) {
            append(text.substring(last, m.range.first))
            val modal = m.groups[1] != null
            withStyle(
                androidx.compose.ui.text.SpanStyle(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    background = if (modal) c.accentTint else Color.Unspecified,
                ),
            ) { append(m.value) }
            last = m.range.last + 1
        }
        append(text.substring(last))
    }
}

@Composable
private fun PdrTable(rows: List<List<String>>) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surfaceMuted)) {
        rows.forEachIndexed { i, row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { j, cell ->
                    Text(
                        cell,
                        style = if (i == 0) ZnakyType.footnote else ZnakyType.subhead,
                        color = if (j == 0) c.textPrimary else c.textSecondary,
                        textAlign = if (j == 0) TextAlign.Start else TextAlign.End,
                        modifier = Modifier.weight(if (j == 0) 2.2f else 1f),
                    )
                }
            }
            if (i < rows.lastIndex) HorizontalDivider(color = c.separator)
        }
    }
}

@Composable
private fun SpeedLimits() {
    val c = ZnakyTheme.colors
    ZCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text("Легковий автомобіль, км/год", style = ZnakyType.footnote, color = c.textTertiary)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Limit("50", "населений пункт")
            Limit("90", "поза містом")
            Limit("110", "дорога з розділювальною смугою")
            Limit("130", "автомагістраль")
        }
    }
}

@Composable
private fun Limit(value: String, label: String) {
    val c = ZnakyTheme.colors
    Column(Modifier.size(width = 76.dp, height = 120.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(SignColors.Red)
                .padding(6.dp)
                .clip(CircleShape)
                .background(Color.White)
                .semantics { contentDescription = "$value км/год, $label" },
            contentAlignment = Alignment.Center,
        ) {
            Text(value, style = ZnakyType.headline, color = SignColors.Black)
        }
        Text(label, style = ZnakyType.caption.copy(fontWeight = ZnakyType.subhead.fontWeight), color = c.textSecondary, textAlign = TextAlign.Center)
    }
}


/** Soft round «up» and «down» buttons at the right edge while the page scrolls (Maks, 2026-12-03). */
@Composable
private fun ScrollArrows(state: androidx.compose.foundation.lazy.LazyListState, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    val scrolling = state.isScrollInProgress
    LaunchedEffect(scrolling, state.firstVisibleItemIndex) {
        if (scrolling) visible = true else { kotlinx.coroutines.delay(2200); visible = false }
    }
    val canUp = state.canScrollBackward
    val canDown = state.canScrollForward
    androidx.compose.animation.AnimatedVisibility(
        visible = visible && (canUp || canDown),
        modifier = modifier.padding(end = 12.dp, bottom = 28.dp),
        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.85f),
        exit = androidx.compose.animation.fadeOut(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                Triple(Icons.Rounded.KeyboardArrowUp, "На початок розділу", canUp),
                Triple(Icons.Rounded.KeyboardArrowDown, "У кінець розділу", canDown),
            ).forEach { (icon, label, enabled) ->
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(c.scrollButton.copy(alpha = if (enabled) 1f else 0.4f))
                        .clickable(enabled = enabled, role = Role.Button, onClickLabel = label) {
                            scope.launch { if (icon == Icons.Rounded.KeyboardArrowUp) state.animateScrollToItem(0) else state.animateScrollToItem(state.layoutInfo.totalItemsCount - 1) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = label, tint = c.onScrollButton.copy(alpha = if (enabled) 1f else 0.7f), modifier = Modifier.size(26.dp))
                }
            }
        }
    }
}


/** «Пункти | Як книга» under the section title: the page itself is «Пункти»; «Як книга» opens the reader. */
@Composable
private fun ReadModeSwitch(onBook: () -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    androidx.compose.foundation.layout.Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.surfaceMuted)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        listOf(
            Triple("Пункти", com.znaky.core.designsystem.R.drawable.ph_list, true),
            Triple("Як книга", com.znaky.core.designsystem.R.drawable.ph_book_open_text, false),
        ).forEach { (label, icon, on) ->
            androidx.compose.foundation.layout.Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (on) c.surface else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab) { if (!on) onBook() },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.Icon(
                    androidx.compose.ui.res.painterResource(icon),
                    contentDescription = null,
                    tint = if (on) c.textPrimary else c.textTertiary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    label,
                    style = ZnakyType.bodyStrong,
                    color = if (on) c.textPrimary else c.textTertiary,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}
