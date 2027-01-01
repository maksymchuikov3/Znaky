package com.znaky.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.PDR_BOOK
import com.znaky.core.model.Question

/**
 * Where the reader opens a clause: a point of a section («16.12» of 16) or, without one, the whole section.
 * [book] is «pdr» or a book of the skipper course («boat», «psvv»); [index] is the place among the points of the section
 * and tells apart points with the same number, -1 when the number is enough.
 */
data class RuleTarget(val section: Int, val point: String?, val book: String = PDR_BOOK, val index: Int = -1)

/**
 * One official clause cited by a question: its name, the text word for word and where it opens:
 * a place in the reader for the Rules, [sourceUrl] for any other document.
 */
data class RuleQuote(val label: String, val text: String, val target: RuleTarget?, val sourceUrl: String? = null)

/**
 * Cited clauses that have their text in the content pack, in the order the question cites them.
 * Nothing of our own is added: a reference without a text is skipped.
 */
fun ruleQuotes(refs: List<String>, rules: Map<String, String>): List<RuleQuote> =
    refs.mapNotNull { ref -> rules[ref]?.takeIf { it.isNotBlank() }?.let { RuleQuote(ruleLabel(ref), it, ruleTarget(ref), sourceUrl(ref)) } }

private const val SIGN = "Знак "
private const val MARKING = "Розмітка "
private val POINT = Regex("""^(\d+)\.\d+(?:\.\d+)*""")

/**
 * The general paragraphs of a group of signs or markings («33.3 (бік дороги)») are printed in the
 * Rules under the last code of the group, so the reader opens there.
 */
private val GROUP_END = mapOf(
    "33.1" to "1.41", "33.2" to "2.6", "33.3" to "3.45", "33.4" to "4.24", "33.5" to "5.82.2", "34.1" to "1.40",
)

/** How a cited key is named: «ПДР п. 9.4», «ПДР п. 8.8 б)», «ПДР розділ 33 · Знак 3.2». Other keys name themselves. */
fun ruleLabel(ref: String): String = when {
    ref.startsWith(SIGN) -> "ПДР розділ 33 · $ref"
    ref.startsWith(MARKING) -> "ПДР розділ 34 · $ref"
    ref.first().isDigit() -> "ПДР п. $ref"
    else -> ref
}

/** Section and point a cited key opens: «Знак 5.16» → 33 / 5.16, «2.10 ґ)» → 2 / 2.10; null when it is not in the Rules. */
fun ruleTarget(ref: String): RuleTarget? {
    waterTarget(ref)?.let { return it }
    val (fixed, code) = when {
        ref.startsWith(SIGN) -> 33 to ref.removePrefix(SIGN)
        ref.startsWith(MARKING) -> 34 to ref.removePrefix(MARKING)
        else -> null to ref
    }
    val match = POINT.find(code) ?: return null
    val section = fixed ?: match.groupValues[1].toInt()
    return RuleTarget(section, if (fixed == null && section >= 33) GROUP_END[match.value] else match.value)
}

private val WATER_POINT = Regex("""^Правила судноплавства п\. (\d+)([.\d]*)""")
private val WATER_ANNEX = Regex("""^Правила судноплавства Д(\d)(?: п\.)? (\S+)""")
private val WATER_FLOATING = Regex("""^Правила судноплавства Д5 табл\. 3(?: (\d+))?$""")
private val WATER_FORM = Regex("""^Типова форма розд\. ([IV]+) п\. (\d+)""")
private val ROMAN = listOf("I", "II", "III", "IV", "V", "VI", "VII")

/** The annexes follow the eight sections of «Правила судноплавства» in the reader. */
private const val WATER_SECTIONS = 8

/** Where the heading of the table of floating signs stands among the points of annex 5; its rows follow it. */
private const val FLOATING_TABLE = 16

/** Place of a clause of the skipper books: «Правила судноплавства п. 6.4.1», «… Д4 А.5», «… Д5 табл. 3 03», «Типова форма розд. II п. 8». */
private fun waterTarget(ref: String): RuleTarget? {
    WATER_FORM.find(ref)?.let { return RuleTarget(ROMAN.indexOf(it.groupValues[1]) + 1, it.groupValues[2], "boat") }
    WATER_POINT.find(ref)?.let { return RuleTarget(it.groupValues[1].toInt(), it.groupValues[1] + it.groupValues[2], "psvv") }
    // The numbers of the rows repeat in the tables of the annex, so the place matters.
    WATER_FLOATING.find(ref)?.let { m ->
        val row = m.groupValues[1]
        return RuleTarget(WATER_SECTIONS + 5, row.ifEmpty { "3" }, "psvv", FLOATING_TABLE + (row.toIntOrNull() ?: 0))
    }
    return WATER_ANNEX.find(ref)?.let { RuleTarget(WATER_SECTIONS + it.groupValues[1].toInt(), it.groupValues[2], "psvv") }
}

private const val LAWS = "https://zakon.rada.gov.ua/laws/show/"

/** Official documents other than the Rules, by the name their keys start with («КУпАП · ст. 263 ч. 1»). */
private val DOCUMENTS = mapOf(
    "Наказ МОЗ № 441" to "z0356-22",
    "КУпАП" to "8073-10",
    "КЗпП" to "322-08",
    "Інструкція МВС і МОЗ № 1452/735" to "z1413-15",
    "Положення № 340" to "z0811-10",
    "Інструкція № 385" to "z0946-10",
    "Закон «Про автомобільний транспорт»" to "2344-14",
    "Закон «Про дорожній рух»" to "3353-12",
    "Правила перевезень пасажирів № 176" to "176-97-%D0%BF",
    "Правила перевезень вантажів № 363" to "z0128-98",
    "Правила перевезень електротранспортом № 1735" to "1735-2004-%D0%BF",
    "Правила охорони праці № 964" to "z1299-12",
    "Положення № 102" to "z0268-98",
)

/** Page of the document on the site of the Verkhovna Rada; null for the Rules, which open in the reader. */
fun sourceUrl(ref: String): String? = DOCUMENTS[ref.substringBefore(" · ")]?.let { LAWS + it }

/** A clause longer than this many characters is folded; the button opens the rest. */
private const val LONG_CLAUSE = 400
private const val CITED_LINES = 7
private const val HEAD_LINES = 2

/** Parts of a stored clause: the head of a list and the cited item are kept as «head … г) item». */
internal fun clauseParts(text: String): List<String> = text.split(" … ")

/**
 * One official clause quoted word for word, the same everywhere an explanation is shown: a blue
 * bar on the left, the name of the clause, its text (the cited item under the head of its list) and
 * the link that opens this very point in the theory (another document: its page on the official site).
 */
@Composable
fun RuleQuoteBlock(quote: RuleQuote, modifier: Modifier = Modifier, named: Boolean = true, onOpen: ((RuleTarget) -> Unit)? = null) {
    val c = ZnakyTheme.colors
    val target = quote.target
    val uriHandler = LocalUriHandler.current
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(12.dp))
            .background(c.background),
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(c.primary))
        Column(Modifier.weight(1f)) {
            Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (named) Text(quote.label, style = ZnakyType.subhead.copy(fontWeight = FontWeight.Bold), color = c.link)
                val parts = clauseParts(quote.text)
                val long = quote.text.length > LONG_CLAUSE
                var whole by rememberSaveable(quote.label) { mutableStateOf(!long) }
                var cut by remember(quote.label) { mutableStateOf(false) }
                val mark = SpanStyle(background = c.primaryTint, fontWeight = FontWeight.SemiBold)
                parts.forEachIndexed { i, part ->
                    val last = i == parts.lastIndex
                    Text(
                        remember(quote.label, part, mark) {
                            buildAnnotatedString {
                                append(part)
                                markRanges(quote.label, part).forEach { addStyle(mark, it.first, it.last + 1) }
                            }
                        },
                        style = ZnakyType.subhead,
                        color = if (last) c.textPrimary else c.textSecondary,
                        // The cited item matters more than the head of its list, so the head gives way first.
                        maxLines = if (whole) Int.MAX_VALUE else if (last) CITED_LINES else HEAD_LINES,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { if (it.hasVisualOverflow) cut = true },
                    )
                }
                if (long && cut) {
                    Text(
                        if (whole) "Згорнути" else "Показати повністю",
                        style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold),
                        color = c.link,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { whole = !whole }
                            .heightIn(min = 48.dp)
                            .wrapContentHeight(Alignment.CenterVertically),
                    )
                }
            }
            val source = quote.sourceUrl
            val open: (() -> Unit)? = when {
                onOpen != null && target != null -> ({ onOpen(target) })
                // Without a browser there is nothing to open the page with.
                source != null -> ({ runCatching { uriHandler.openUri(source) } })
                else -> null
            }
            val action = if (target != null) "Відкрити в теорії" else "Відкрити джерело"
            if (open != null) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.separator))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = open)
                        .semantics { contentDescription = "$action: ${quote.label}" }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = c.link, modifier = Modifier.size(18.dp))
                    Text(
                        action,
                        style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold),
                        color = c.link,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.link, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/**
 * Questions the Rules or another document do have a norm for, but the official answer differs from its
 * current text or the picture does not settle which item applies. Nothing is said about the norm there.
 */
private val DISPUTED = setOf(
    "o-14-52", "o-36-8", "o-39-5", "o-46-3", "o-48-51", "o-48-53", "o-48-54", "o-48-55", "o-48-64", "o-48-65",
    "o-52-21", "o-52-22", "o-52-26", "o-52-30", "o-52-33", "o-52-42", "o-52-45", "o-52-53", "o-52-54", "o-52-62", "o-52-63", "o-52-64",
    "o-54-9", "o-54-14", "o-54-19",
)

/** «Будова» that a technical question belongs to: «ice» for a car, «moto» for a motorcycle; null for other questions. */
fun vehicleKind(question: Question): String? = when (question.topicId) {
    "cat-b-45" -> "ice"
    "cat-a-43" -> "moto"
    else -> null
}

/** The words of [NoRuleBlock], for the voice too. */
internal fun noRuleLines(question: Question): List<String> =
    listOfNotNull(NO_CLAUSE.takeIf { question.id !in DISPUTED }, OFFICIAL_ANSWER)

private const val NO_CLAUSE = "Окремої норми в ПДР немає"
private const val OFFICIAL_ANSWER = "Відповідь — за офіційною базою ГСЦ МВС"

/** What an official question without a clause to quote says instead: where its answer comes from. */
@Composable
fun NoRuleBlock(question: Question, modifier: Modifier = Modifier, onOpenVehicle: ((kind: String) -> Unit)? = null) {
    val c = ZnakyTheme.colors
    val kind = vehicleKind(question)
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.background)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (question.id !in DISPUTED) {
                Text(NO_CLAUSE, style = ZnakyType.subhead.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
            }
            Text(OFFICIAL_ANSWER, style = ZnakyType.subhead, color = c.textSecondary)
        }
        if (kind != null && onOpenVehicle != null) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.separator))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { onOpenVehicle(kind) }.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    if (kind == "moto") "Будова мотоцикла" else "Будова авто",
                    style = ZnakyType.subhead.copy(fontWeight = FontWeight.SemiBold), color = c.link, modifier = Modifier.weight(1f),
                )
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.link, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/**
 * «Чому так?»: every cited clause word for word, or the source of the answer when there is none to quote.
 * With a checked explanation of our own the reasons stand in the cards of the answers ([AnswerReason]), and this
 * card keeps the rule to remember with the source folded under it.
 * The same after an answer in practice, in the review of the exam and after a similar question.
 * It is read aloud when «Озвучення пояснень» is on and the card is [active]: see [ExplanationHeader].
 */
@Composable
fun ExplanationContent(
    question: Question,
    rules: Map<String, String>,
    modifier: Modifier = Modifier,
    onOpenVehicle: ((kind: String) -> Unit)? = null,
    active: Boolean = true,
    onOpenTheory: (RuleTarget) -> Unit,
) {
    val c = ZnakyTheme.colors
    val quotes = ruleQuotes(question.ruleRefs, rules)
    if (quotes.isEmpty() && !question.official) return
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val own = question.explanation
        val title = if (own != null) "Правило" else if (quotes.isEmpty()) null else "Чому так?"
        ExplanationHeader(title, question, quotes, active)
        if (own != null) CheckedRule(own.rule, quotes, question, onOpenVehicle, onOpenTheory)
        else if (quotes.isEmpty()) NoRuleBlock(question, onOpenVehicle = onOpenVehicle)
        else quotes.forEach { RuleQuoteBlock(it, onOpen = onOpenTheory) }
    }
}

/** Why this very answer is right or wrong, under its text and a thin line. */
@Composable
fun AnswerReason(text: String, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    Column(modifier.fillMaxWidth().padding(top = 7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.textPrimary.copy(alpha = 0.14f)))
        Text(text, style = ZnakyType.subhead, color = c.textPrimary)
    }
}

/** The rule to remember, who stands behind the text, and the source: clauses fold out word for word. */
@Composable
private fun CheckedRule(
    text: String,
    quotes: List<RuleQuote>,
    question: Question,
    onOpenVehicle: ((kind: String) -> Unit)?,
    onOpenTheory: (RuleTarget) -> Unit,
) {
    val c = ZnakyTheme.colors
    Text(text, style = ZnakyType.callout, color = c.textPrimary)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = c.success, modifier = Modifier.size(16.dp))
        Text("Перевірено експертом", style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textSecondary)
    }
    if (quotes.isEmpty()) NoRuleBlock(question, onOpenVehicle = onOpenVehicle)
    quotes.forEach { quote ->
        var open by rememberSaveable(quote.label) { mutableStateOf(false) }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClickLabel = if (open) "Згорнути" else "Показати цитату") { open = !open }
                .semantics { stateDescription = if (open) "Розгорнуто" else "Згорнуто" }
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(quote.label, style = ZnakyType.subhead.copy(fontWeight = FontWeight.Bold), color = c.link, modifier = Modifier.weight(1f))
            Icon(
                if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null, tint = c.link, modifier = Modifier.size(22.dp),
            )
        }
        if (open) RuleQuoteBlock(quote, named = false, onOpen = onOpenTheory)
    }
}
