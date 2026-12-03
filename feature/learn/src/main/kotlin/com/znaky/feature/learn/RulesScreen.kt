package com.znaky.feature.learn

import androidx.compose.foundation.background
import android.content.Context
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.flow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import com.znaky.core.designsystem.R as DsR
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
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.ListRow
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.ZCard
import com.znaky.core.designsystem.theme.SignColors
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.model.ExamBlock
import com.znaky.core.model.Topic
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Ids of the official topics of ПДР sections 1–34: «tr-12», «tr-33-4». */
private const val ROAD_TOPIC_PREFIX = "tr-"

/** A section test: the section's topics (comma-separated), a title, and how many questions (null = all). */
internal data class SectionTest(val topics: String, val title: String, val count: Int?, val filter: String? = null)

@HiltViewModel
internal class RulesViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val questions: QuestionRepository,
) : ViewModel() {
    private val appContext = context
    private val books = mutableMapOf<String, StateFlow<PdrBook?>>()
    private val prefs = context.getSharedPreferences("theory_read", Context.MODE_PRIVATE)

    /** ПДР sections already read, as «pdr-12» (the home book reads the same set). */
    val read = MutableStateFlow(prefs.getStringSet("read", emptySet()).orEmpty().toSet())

    fun markRead(bookKey: String, section: Int) {
        val id = "$bookKey-$section"
        if (id in read.value) return
        read.value = read.value + id
        prefs.edit().putStringSet("read", read.value).apply()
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

    /**
     * Official question topics of each ПДР section, for the section test: «33» spans the seven
     * sign groups (33.1 … 33.7), the others have one topic each.
     */
    val topics: StateFlow<Map<Int, List<Topic>>> = questions.observeTopics()
        .map { list ->
            list.filter { it.block == ExamBlock.TRAFFIC_RULES && it.id.startsWith(ROAD_TOPIC_PREFIX) }
                .groupBy { it.number.substringBefore('.').toIntOrNull() ?: 0 }
                .filterKeys { it in 1..34 }
        }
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
    viewModel: RulesViewModel = hiltViewModel(),
) {
    val book by viewModel.book(bookKey).collectAsStateWithLifecycle()
    val pdr = book ?: return LoadingBox()
    if (bookKey == PdrText.PDR && !moto) {
        val read by viewModel.read.collectAsStateWithLifecycle()
        val topics by viewModel.topics.collectAsStateWithLifecycle()
        val tests = topics.mapValues { (_, list) -> list.sumOf { it.questionCount } }
        return TheoryScreen(pdr, read, tests, onBack, onOpen, onOpenSigns, onOpenMarkings, onOpenOfficer, onOpenMedicine)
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
            pdrSections(pdr, query.trim().lowercase(), { "${PdrText.PDR}-${it.n}" in read }, null, tests, onOpen)
        } else item(key = "list") {
            GroupedList(Modifier.padding(horizontal = 16.dp), header = "Розділи ${pdr.sectionNumber(1)}–${pdr.sectionNumber(pdr.sections.size)}") {
                pdr.sections.forEachIndexed { i, s ->
                    ListRow(
                        title = s.title,
                        subtitle = "${pointsLabel(s)} · ${s.readMinutes} хв читання",
                        showDivider = i > 0,
                        onClick = { onOpen(s.n) },
                        leading = { NumberBadge(pdr.sectionNumber(s.n)) },
                    )
                }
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
internal fun RuleSectionScreen(
    section: Int,
    bookKey: String,
    moto: Boolean,
    onBack: () -> Unit,
    onTest: (SectionTest) -> Unit,
    onOpenSign: (group: String, code: String) -> Unit,
    onOpenMarkings: () -> Unit,
    onOpenSection: (Int) -> Unit = {},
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
        PdrText.BOAT -> allTopics.filter { it.id in BoatSectionTopics[s.n].orEmpty() }
        else -> emptyList()
    }
    // Motorcycle questions cite the same points; they join the per-point practice of the moto rules.
    val pointTopics = sectionTopics + if (moto) allTopics.filter { it.id.startsWith("mo-") } else emptyList()
    val questionCount = sectionTopics.sumOf { it.questionCount }
    val testTopics = sectionTopics.joinToString(",") { it.id }
    val testTitle = "Тест · розділ ${s.n}"
    val c = ZnakyTheme.colors
    val listState = rememberLazyListState()
    val atEnd by remember { derivedStateOf { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index == listState.layoutInfo.totalItemsCount - 1 } }
    LaunchedEffect(atEnd) { if (atEnd) viewModel.markRead(bookKey, s.n) }
    val scope = rememberCoroutineScope()
    val narrator = rememberSectionNarrator()
    val perPoint by produceState(emptyMap<String, Int>(), pointTopics) { value = if (bookKey != PdrText.PDR || pointTopics.isEmpty()) emptyMap() else viewModel.questionsPerPoint(pointTopics.map { it.id }) }
    // Lazy-list position of every point, for the contents card at the top.
    val pointAt = HashMap<Int, Int>()
    var position = 2 // «top» and «title»
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        state = listState,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // This block can run again without the screen recomposing: count positions from the start each time.
        pointAt.clear()
        position = 2
        item(key = "top") { TopBar(onBack = onBack, backLabel = "Розділ ${book?.sectionNumber(s.n)}") }
        item(key = "title") { LargeTitle(s.title, subtitle = "${pointsLabel(s)} · ${s.readMinutes} хв читання") }
        if (questionCount > 0) {
            position++
            item(key = "testTop") {
                TestCard(s.n, questionCount, compact = true, onShort = { onTest(SectionTest(testTopics, testTitle, SHORT_TEST)) }, onAll = { onTest(SectionTest(testTopics, testTitle, null)) })
            }
        }
        val contents = s.points.withIndex().filter { !it.value.note && !it.value.excluded }
        if (contents.size in 3..40) {
            position++
            item(key = "toc") {
                SectionContents(contents.map { it.value }, narrator) { k -> scope.launch { listState.animateScrollToItem(pointAt[contents[k].index] ?: 0) } }
            }
        }
        if (s.n == 12 && bookKey == PdrText.PDR) { position++; item(key = "speed") { SpeedLimits() } }
        if (s.intro.isNotEmpty()) { position++; item(key = "intro") { Blocks(s.intro, Modifier.padding(horizontal = 20.dp)) } }
        s.points.forEachIndexed { i, p ->
            if (p.heading != null) {
                position++
                item(key = "h$i") {
                    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(p.heading, style = ZnakyType.title2, color = c.textPrimary)
                        if (p.headingIntro.isNotEmpty()) Blocks(p.headingIntro)
                    }
                }
            }
            pointAt[i] = position++
            item(key = "p$i") {
                when (if (bookKey == PdrText.PDR) s.n else 0) {
                    33 -> {
                        val signs = p.linkedSigns()
                        PointCard(p, signs = signs, moto = moto, onClick = signs.firstOrNull()?.let { first -> { onOpenSign(first.group, first.code) } })
                    }
                    34 -> PointCard(p, moto = moto, onClick = if (p.note) null else onOpenMarkings)
                    else -> {
                        val n = perPoint[p.n] ?: 0
                        PointCard(p, moto = moto, questions = n, onQuestions = { onTest(SectionTest(pointTopics.joinToString(",") { it.id }, "Тест · п. ${p.n}", null, "ref:${p.n}")) })
                    }
                }
            }
        }
        if (s.footnote.isNotEmpty()) item(key = "foot") { Blocks(s.footnote, Modifier.padding(horizontal = 20.dp)) }
        val sections = book?.sections.orEmpty()
        val next = sections.getOrNull(sections.indexOfFirst { it.n == s.n } + 1)
        if (questionCount > 0) {
            item(key = "train") {
                TestCard(s.n, questionCount, compact = false, onShort = { onTest(SectionTest(testTopics, testTitle, SHORT_TEST)) }, onAll = { onTest(SectionTest(testTopics, testTitle, null)) })
            }
        }
        item(key = "nav") {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (next != null) ZButton("Далі: розділ ${book?.sectionNumber(next.n)} · ${next.title}", onClick = { onOpenSection(next.n) }, modifier = Modifier.fillMaxWidth())
                ZButton("До всіх розділів", onClick = onBack, kind = ButtonKind.Tinted, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** «У цьому розділі»: the points with their first words; a tap scrolls to the point. */
@Composable
private fun SectionContents(points: List<PdrPoint>, narrator: SectionNarrator, onJump: (Int) -> Unit) {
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
                val on = narrator.playing && narrator.current == p.label
                val label = if (on) "Зупинити озвучення" else "Слухати пункт ${p.label}"
                Box(
                    Modifier.size(36.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = label, enabled = !narrator.missing) { narrator.toggle(p.spokenLines(), p.label) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (on) rememberVectorPainter(Icons.Rounded.Stop) else painterResource(DsR.drawable.ph_speaker_high),
                        contentDescription = label,
                        tint = c.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        if (points.size > 6) {
            Text(
                if (expanded) "Сховати" else "Усі ${points.size} пунктів",
                style = ZnakyType.footnote,
                color = c.link,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { expanded = !expanded }.padding(vertical = 8.dp, horizontal = 2.dp),
            )
        }
    }
}

/** Question themes of the boat bank that belong to each section of the boat book. */
private val BoatSectionTopics = mapOf(
    1 to listOf("bt-01"),
    2 to listOf("bt-02", "bt-03", "bt-04"),
    3 to listOf("bt-05"),
    5 to listOf("bt-08"),
)

/** Questions in a short section test. */
private const val SHORT_TEST = 10

/**
 * «Тест за розділом»: official questions of this section only. The compact card sits under the
 * title, the full one closes the section after the last point.
 */
@Composable
private fun TestCard(section: Int, questions: Int, compact: Boolean, onShort: () -> Unit, onAll: () -> Unit) {
    val c = ZnakyTheme.colors
    ZCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 0.dp else 8.dp), radius = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.primaryTint), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Quiz, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(if (compact) "Тест за розділом $section" else "Закріпіть розділ $section", style = ZnakyType.headline, color = c.textPrimary)
                Text("$questions питань лише з цього розділу", style = ZnakyType.subhead, color = c.textSecondary)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (questions > SHORT_TEST) {
                ZButton("$SHORT_TEST питань", onClick = onShort, modifier = Modifier.weight(1f))
            }
            ZButton("Усі $questions", onClick = onAll, modifier = Modifier.weight(1f), kind = if (questions > SHORT_TEST) ButtonKind.Tinted else ButtonKind.Primary)
        }
        if (!compact) {
            Text(
                "Помилки потраплять у «Повторення».",
                style = ZnakyType.footnote.copy(fontWeight = ZnakyType.subhead.fontWeight),
                color = c.textTertiary,
                modifier = Modifier.padding(top = 8.dp),
            )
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
private fun PointCard(p: PdrPoint, signs: List<RoadSignInfo> = emptyList(), moto: Boolean = false, questions: Int = 0, onQuestions: () -> Unit = {}, onClick: (() -> Unit)? = null) {
    val c = ZnakyTheme.colors
    ZCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), radius = 18.dp, onClick = onClick) {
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
                "li" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(b.mark.orEmpty(), style = ZnakyType.bodyStrong, color = c.teal, modifier = Modifier.width(28.dp))
                    Text(b.text, style = ZnakyType.body, color = text, modifier = Modifier.weight(1f))
                }
                "note" -> Text(
                    b.text,
                    style = ZnakyType.subhead,
                    color = c.textSecondary,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.sandTint).padding(12.dp),
                )
                "table" -> PdrTable(b.rows)
                else -> Text(b.text, style = ZnakyType.body, color = text)
            }
        }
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
