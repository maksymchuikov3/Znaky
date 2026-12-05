package com.znaky.feature.exam

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyTheme

/** Dashed tear line of the exam ticket, with two half-circle notches at the card edges. */
@Composable
internal fun TicketPerforation(modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    Box(modifier.fillMaxWidth().height(22.dp)) {
        Canvas(Modifier.fillMaxWidth().height(22.dp)) {
            val y = size.height / 2
            drawLine(
                color = c.separator,
                start = Offset(18.dp.toPx(), y),
                end = Offset(size.width - 18.dp.toPx(), y),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx())),
            )
            val r = 11.dp.toPx()
            drawCircle(c.background, r, Offset(0f, y))
            drawCircle(c.background, r, Offset(size.width, y))
        }
    }
}

/** Small square used for the mistake counter: outlined when free, filled when used. */
@Composable
internal fun MistakeSquare(used: Boolean, size: Dp = 14.dp, highlight: Boolean = false) {
    val c = ZnakyTheme.colors
    val shape = RoundedCornerShape(4.dp)
    Box(
        Modifier.size(size).clip(shape)
            .background(if (used || highlight) c.error.copy(alpha = if (used) 1f else 0.9f) else c.errorTint)
            .border(1.5.dp, c.error, shape),
    )
}

/** Vertical dashed divider between the ticket's number fields. */
@Composable
internal fun DashedDivider(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawLine(
            color = color,
            start = Offset(size.width / 2, 0f),
            end = Offset(size.width / 2, size.height),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
        )
    }
}

