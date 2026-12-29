package com.znaky.feature.visual.situations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.znaky.core.art.ArtCanvas
import com.znaky.core.art.Officer
import com.znaky.core.art.OfficerScheme
import com.znaky.core.art.Situations3D
import com.znaky.core.art.Traffic3D
import com.znaky.core.art.fill
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.art.ArtImage
import com.znaky.core.designsystem.component.ZCard
import com.znaky.core.designsystem.component.ZSheet
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

private val Red = Color(0xFFE2574C)

/** Who is who: the number on the scene, the colour and the name. The red car is the one asked about. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SceneLegend(s: Situations3D.Situation, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        s.right.play.actors.filter { it.labelled }.forEachIndexed { i, a ->
            val name = a.label; val color = a.color
            val me = a.id == "me"
            Row(
                Modifier
                    .heightIn(min = 34.dp)
                    .clip(CircleShape)
                    .background(if (me) c.errorTint else c.surface)
                    .padding(start = 6.dp, end = 12.dp)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape)
                        .background(if (me) Red else c.surface)
                        .border(2.5.dp, if (me) Red else Color(color), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("${i + 1}", style = ZnakyType.caption, color = if (me) Color.White else c.textPrimary) }
                Text(
                    if (me && name == "Червоний") "Червоний · про нього питання" else name,
                    style = ZnakyType.footnote.copy(fontWeight = FontWeight.Medium),
                    color = if (me) c.error else c.textPrimary, maxLines = 1,
                )
            }
        }
    }
}

/** The key of the scene in close-up, with a way into «how to read it». */
@Composable
internal fun SceneKeyRow(key: SceneKey, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    ZCard(modifier.fillMaxWidth(), onClick = onOpen, radius = 20.dp, contentPadding = PaddingValues(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // A sign is shown large: it has to be read at a glance.
            if (key is SceneKey.Sign) SignArt(key, 72.dp, Modifier.padding(4.dp))
            else Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(c.surfaceMuted), contentAlignment = Alignment.Center) {
                KeyArt(key, Modifier.size(40.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(key.title(), style = ZnakyType.bodyStrong, color = c.textPrimary)
                Text(key.subtitle(), style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textSecondary)
            }
            Text("Як читати", style = ZnakyType.footnote, color = c.link)
            Icon(painterResource(R.drawable.ph_caret_right), contentDescription = null, tint = c.link, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
internal fun KeyArt(key: SceneKey, modifier: Modifier = Modifier) {
    ArtImage(null, modifier) {
        when (key) {
            is SceneKey.Officer -> Officer.pose(this, key.pose)
            is SceneKey.Sign -> Traffic3D.sign(this, key.code)
            is SceneKey.Light -> lightPost(this, key.light)
            SceneKey.Equal -> crossroads(this)
        }
    }
}

/** The sign with what hangs under it, as on the post in the scene, as large as they fit. */
@Composable
private fun SignArt(key: SceneKey.Sign, size: Dp, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        ArtImage(null, Modifier.size(size)) { Traffic3D.sign(this, key.code) }
        key.second?.let { ArtImage(null, Modifier.size(size * if (key.plate) 0.7f else 0.9f)) { Traffic3D.sign(this, it) } }
    }
}

/** A traffic light head with the red car's signal lit. */
private fun lightPost(c: ArtCanvas, light: Traffic3D.Light) {
    val h = c.height; val w = h * 0.42f; val x = (c.width - w) / 2
    c.rect(x, 0f, x + w, h, fill(0xFF3A3F47), radius = w * 0.32f)
    val off = 0xFF5A616B
    val r = w * 0.3f
    val cx = c.width / 2
    c.circle(cx, h * 0.19f, r, fill(if (light == Traffic3D.Light.RED) 0xFFE0566A else off))
    c.circle(cx, h * 0.5f, r, fill(if (light == Traffic3D.Light.YELLOW || light == Traffic3D.Light.FLASH_YELLOW) 0xFFF2C14E else off))
    c.circle(cx, h * 0.81f, r, fill(if (light == Traffic3D.Light.GREEN) 0xFF46C07A else off))
}

/** Plain crossroads glyph for a crossroads without signs. */
private fun crossroads(c: ArtCanvas) {
    val s = minOf(c.width, c.height); val x = (c.width - s) / 2; val y = (c.height - s) / 2
    c.rect(x + s * 0.36f, y, x + s * 0.64f, y + s, fill(0xFF8A929C), radius = s * 0.04f)
    c.rect(x, y + s * 0.36f, x + s, y + s * 0.64f, fill(0xFF8A929C), radius = s * 0.04f)
}

/** «Як читати»: what the key is and how it is read, before the answer. Nothing here tells who goes. */
@Composable
internal fun SceneKeySheet(key: SceneKey, onDismiss: () -> Unit) {
    val c = ZnakyTheme.colors
    ZSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(key.title(), style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.semantics { heading() })
            when (key) {
                is SceneKey.Officer -> {
                    Text(
                        "Важить, яким боком регулювальник стоїть до червоного: грудьми, спиною, правим чи лівим боком, і що показують руки.",
                        style = ZnakyType.subhead, color = c.textSecondary,
                    )
                    ArtImage(
                        "Схема: регулювальник у центрі перехрестя, червоний ${key.sideText}",
                        Modifier.fillMaxWidth().widthIn(max = 320.dp).aspectRatio(1f).clip(RoundedCornerShape(20.dp)),
                    ) { OfficerScheme.draw(this, key.pose, key.side.toString(), answers = false, dark = c.isDark) }
                    Poses(key.pose)
                    Text("Хто куди може їхати, видно в розборі після відповіді.", style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textTertiary)
                }
                is SceneKey.Sign -> {
                    SignArt(key, 176.dp, Modifier.align(Alignment.CenterHorizontally))
                    Text(key.subtitle(), style = ZnakyType.subhead, color = c.textSecondary)
                }
                is SceneKey.Light -> {
                    KeyArt(key, Modifier.size(width = 60.dp, height = 120.dp).align(Alignment.CenterHorizontally))
                    Text("Сигнал для червоного — світлофор праворуч від його смуги. ${key.subtitle()}.", style = ZnakyType.subhead, color = c.textSecondary)
                }
                SceneKey.Equal -> Text(key.subtitle() + ".", style = ZnakyType.subhead, color = c.textSecondary)
            }
        }
    }
}

/** The three main signals side by side, the one in the scene marked. */
@Composable
private fun Poses(current: String) {
    val c = ZnakyTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (p in listOf("sides", "forward", "up")) {
            val on = p == current
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) c.primaryTint else c.surfaceMuted).padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ArtImage(null, Modifier.size(width = 34.dp, height = 56.dp)) { Officer.pose(this, p) }
                Text(
                    poseName(p), style = ZnakyType.caption.copy(fontWeight = if (on) FontWeight.Bold else FontWeight.Medium),
                    color = if (on) c.onPrimaryTint else c.textSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/** In the breakdown: what the key shows, with the allowed directions drawn. */
@Composable
internal fun SceneKeyCard(key: SceneKey) {
    val c = ZnakyTheme.colors
    ZCard(Modifier.fillMaxWidth()) {
        Text(
            when (key) {
                is SceneKey.Officer -> "ЩО ПОКАЗУЄ РЕГУЛЮВАЛЬНИК"
                is SceneKey.Sign -> "ЩО ОЗНАЧАЄ ЗНАК"
                is SceneKey.Light -> "ЩО ПОКАЗУЄ СВІТЛОФОР"
                SceneKey.Equal -> "ПЕРЕХРЕСТЯ"
            },
            style = ZnakyType.caption, color = c.textTertiary, modifier = Modifier.padding(bottom = 10.dp).semantics { heading() },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (key is SceneKey.Officer) {
                ArtImage(
                    "Схема сигналу: зелені стрілки — куди можна, червоне — заборонено",
                    Modifier.size(132.dp).clip(RoundedCornerShape(16.dp)),
                ) { OfficerScheme.draw(this, key.pose, key.side.toString(), answers = true, dark = c.isDark) }
            } else if (key is SceneKey.Sign) {
                SignArt(key, 88.dp)
            } else {
                Box(Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(c.surfaceMuted), contentAlignment = Alignment.Center) { KeyArt(key, Modifier.size(56.dp)) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (key is SceneKey.Officer) poseName(key.pose) else key.title(), style = ZnakyType.bodyStrong, color = c.textPrimary)
                Text(key.subtitle(), style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = c.textSecondary)
                if (key is SceneKey.Officer) {
                    Dot(Color(0xFF2FA66F), "дозволено")
                    Dot(Color(0xFFE0566A), "заборонено")
                }
            }
        }
    }
}

@Composable
private fun Dot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(text, style = ZnakyType.footnote.copy(fontWeight = FontWeight.Normal), color = ZnakyTheme.colors.textSecondary)
    }
}
