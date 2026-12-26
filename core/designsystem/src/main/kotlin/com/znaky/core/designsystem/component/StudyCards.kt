package com.znaky.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** The main button of a screen: one per screen. */
@Composable
fun StudyAction(label: String, action: () -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    val ink = if (c.isDark) Color(0xFF101329) else c.onPrimary
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
        .background(if (c.isDark) Color(0xFFA9ACFF) else c.primary)
        .clickable(role = Role.Button, onClick = action).heightIn(min = 48.dp).padding(10.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = ZnakyType.bodyStrong, color = ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f, fill = false))
        Icon(painterResource(R.drawable.ph_caret_right), null, tint = ink, modifier = Modifier.padding(start = 6.dp).size(18.dp))
    }
}

/** Practice that nobody has to do. */
@Composable
fun QuietAction(label: String, action: () -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(c.primaryTint)
        .clickable(role = Role.Button, onClick = action).heightIn(min = 48.dp).padding(10.dp), contentAlignment = Alignment.Center) {
        Text(label, style = ZnakyType.bodyStrong, color = c.link, textAlign = TextAlign.Center)
    }
}

/** Seven days have to fit a 320 dp screen with any phone font: their text grows by a quarter at most. */
@Composable
fun cellText(size: Int): TextUnit {
    val density = LocalDensity.current
    return with(density) { (size * density.fontScale.coerceAtMost(1.25f)).dp.toSp() }
}

@Composable
fun Group(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(ZnakyTheme.colors.surface)) {
        content()
    }
}

@Composable
fun Divider() {
    HorizontalDivider(Modifier.padding(start = 58.dp), thickness = 1.dp, color = ZnakyTheme.colors.separator)
}

@Composable
fun IconBadge(icon: Int, fg: Color, bg: Color) {
    Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(bg), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun LinkRow(icon: Int, fg: Color, bg: Color, title: String, value: String, stacked: Boolean = false, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, fg, bg)
        Spacer(Modifier.width(14.dp))
        // A large phone font leaves no room for both on one line: the value goes under the title.
        val large = stacked || LocalDensity.current.fontScale >= 1.3f
        Column(Modifier.weight(1f)) {
            Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            if (large && value.isNotEmpty()) Text(value, style = ZnakyType.callout, color = c.textSecondary)
        }
        if (!large) Text(value, style = ZnakyType.callout, color = c.textSecondary, maxLines = 1)
        Icon(painterResource(R.drawable.ph_caret_right), contentDescription = null, tint = c.textTertiary, modifier = Modifier.padding(start = 4.dp).size(16.dp))
    }
}

/** iOS-style switch, drawn only: the whole row is the toggle target. */
@Composable
fun IosSwitch(checked: Boolean) {
    val c = ZnakyTheme.colors
    val track by animateColorAsState(if (checked) c.primary else c.surfaceMuted, label = "switchTrack")
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, label = "switchThumb")
    Box(Modifier.size(width = 51.dp, height = 31.dp).clip(CircleShape).background(track).padding(2.dp)) {
        Box(Modifier.offset(x = x).size(27.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White))
    }
}
