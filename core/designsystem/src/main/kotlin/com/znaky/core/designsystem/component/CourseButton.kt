package com.znaky.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** Fill, text and the quiet line of a main button. */
class CourseColors(val fill: Color, val ink: Color, val quiet: Color)

/** The way on through the course and «Теорія ПДР»: exact fills and white names from Maks (2026-12-28), the same in both themes. */
val GoOnColors = CourseColors(Color(0xFF2F7359), Color.White, Color(0xFFF4F6F5))
val TheoryColors = CourseColors(Color(0xFF39494F), Color.White, Color(0xFFF4F6F5))

/** Beside a more important button: tinted, as [ButtonKind.Tinted]. */
@Composable
fun quietCourseColors(): CourseColors = ZnakyTheme.colors.let { CourseColors(it.primaryTint, it.onPrimaryTint, it.onPrimaryTint) }

/** A step of the course: a bold [title] and one quiet line with the section or topic it opens. */
@Composable
fun CourseButton(
    title: String,
    detail: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: CourseColors = GoOnColors,
    @DrawableRes icon: Int = R.drawable.ph_play,
    onClickLabel: String? = null,
) {
    // «Продовжити навчання» stays on one line at 320 dp.
    val narrow = LocalConfiguration.current.screenWidthDp < 360
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.fill)
            .clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = colors.ink, modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = if (narrow) ZnakyType.title2.copy(fontSize = 18.sp) else ZnakyType.title2, color = colors.ink)
            // Always one line: a long name ends with «…».
            if (detail.isNotEmpty()) Text(detail, style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = colors.quiet, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
