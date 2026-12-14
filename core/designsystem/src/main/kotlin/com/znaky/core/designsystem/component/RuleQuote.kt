package com.znaky.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/**
 * One clause of the Rules quoted word for word, the same everywhere an explanation is shown:
 * a blue bar on the left, the bold blue label («ПДР 4.14 г)», «Знак 3.2») and the clause after a dash.
 */
@Composable
fun RuleQuoteBlock(label: String, text: String, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(12.dp))
            .background(c.background),
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(c.primary))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = c.link, fontWeight = FontWeight.Bold)) { append(label) }
                append(" — $text")
            },
            style = ZnakyType.subhead,
            color = c.textSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

/** How a cited key is named on the card: points of the Rules as «ПДР 9.4», signs and markings by their own key. */
fun ruleLabel(ref: String): String = if (ref.first().isDigit()) "ПДР $ref" else ref
