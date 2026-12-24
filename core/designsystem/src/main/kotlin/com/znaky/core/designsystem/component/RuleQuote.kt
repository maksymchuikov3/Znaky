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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** Where the reader opens a clause: a point of a section («16.12» of 16) or, without one, the whole section. */
data class RuleTarget(val section: Int, val point: String?)

/** One clause of the Rules cited by a question: its name, the text word for word and its place in the reader. */
data class RuleQuote(val label: String, val text: String, val target: RuleTarget?)

/**
 * Cited clauses that have their text in the content pack, in the order the question cites them.
 * Nothing of our own is added: a reference without a text is skipped.
 */
fun ruleQuotes(refs: List<String>, rules: Map<String, String>): List<RuleQuote> =
    refs.mapNotNull { ref -> rules[ref]?.takeIf { it.isNotBlank() }?.let { RuleQuote(ruleLabel(ref), it, ruleTarget(ref)) } }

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

/** How a cited key is named: «ПДР п. 9.4», «ПДР п. 8.8 б)», «ПДР, розділ 33 · Знак 3.2». Other keys name themselves. */
fun ruleLabel(ref: String): String = when {
    ref.startsWith(SIGN) -> "ПДР, розділ 33 · $ref"
    ref.startsWith(MARKING) -> "ПДР, розділ 34 · $ref"
    ref.first().isDigit() -> "ПДР п. $ref"
    else -> ref
}

/** Section and point a cited key opens: «Знак 5.16» → 33 / 5.16, «2.10 ґ)» → 2 / 2.10; null when it is not in the Rules. */
fun ruleTarget(ref: String): RuleTarget? {
    val (fixed, code) = when {
        ref.startsWith(SIGN) -> 33 to ref.removePrefix(SIGN)
        ref.startsWith(MARKING) -> 34 to ref.removePrefix(MARKING)
        else -> null to ref
    }
    val match = POINT.find(code) ?: return null
    val section = fixed ?: match.groupValues[1].toInt()
    return RuleTarget(section, if (fixed == null && section >= 33) GROUP_END[match.value] else match.value)
}

/** Parts of a stored clause: the head of a list and the cited item are kept as «head … г) item». */
internal fun clauseParts(text: String): List<String> = text.split(" … ")

/**
 * One clause of the Rules quoted word for word, the same everywhere an explanation is shown: a blue
 * bar on the left, the name of the clause, its text (the cited item under the head of its list) and
 * the link that opens this very point in the theory.
 */
@Composable
fun RuleQuoteBlock(quote: RuleQuote, modifier: Modifier = Modifier, onOpen: ((RuleTarget) -> Unit)? = null) {
    val c = ZnakyTheme.colors
    val target = quote.target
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
                Text(quote.label, style = ZnakyType.subhead.copy(fontWeight = FontWeight.Bold), color = c.link)
                val parts = clauseParts(quote.text)
                parts.forEachIndexed { i, part ->
                    Text(part, style = ZnakyType.subhead, color = if (i == parts.lastIndex) c.textPrimary else c.textSecondary)
                }
            }
            if (onOpen != null && target != null) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.separator))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { onOpen(target) }
                        .semantics { contentDescription = "Відкрити в теорії: ${quote.label}" }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = c.link, modifier = Modifier.size(18.dp))
                    Text(
                        "Відкрити в теорії",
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
