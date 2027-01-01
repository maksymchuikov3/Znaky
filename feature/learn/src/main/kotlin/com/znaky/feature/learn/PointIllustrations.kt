package com.znaky.feature.learn

import android.content.Context
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.znaky.core.art.Markings
import com.znaky.core.designsystem.art.ArtImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One picture under a point of the Rules: our own drawing, in a light and a dark version. [after] is the block of the
 * point (from 0) the picture follows, null = the end of the point. A [blink] picture has a second frame
 * «<file>_L_off.webp» with the flashing signals switched off.
 */
@Serializable
internal data class PointIllustration(val file: String, val caption: String, val after: Int? = null, val blink: Boolean = false)

/** The text of a point cut where its pictures go: each run of blocks with the pictures that follow it. */
internal fun textWithPictures(blocks: List<PdrBlock>, pictures: List<PointIllustration>): List<Pair<List<PdrBlock>, List<PointIllustration>>> {
    val last = blocks.lastIndex
    val cuts = pictures.groupBy { (it.after ?: last).coerceAtMost(last) }.toSortedMap()
    var from = 0
    return buildList {
        cuts.forEach { (at, ills) ->
            add(blocks.subList(from, at + 1) to ills)
            from = at + 1
        }
        if (from <= last) add(blocks.subList(from, last + 1) to emptyList())
    }
}

/**
 * Pictures for the points of the Rules, from assets/pdr/ill. The text of the Rules is never changed: a picture only
 * goes under its point, with the caption «Мал. N».
 */
internal object PointIllustrations {
    private var index: Map<String, List<PointIllustration>>? = null
    private val json = Json { ignoreUnknownKeys = true }

    fun forPoint(context: Context, point: String): List<PointIllustration> {
        val all = index ?: runCatching {
            context.assets.open("pdr/ill/index.json").bufferedReader().use {
                json.decodeFromString<Map<String, List<PointIllustration>>>(it.readText())
            }
        }.getOrDefault(emptyMap()).also { index = it }
        return all[point].orEmpty()
    }
}

/** Pictures with their captions; [dark] picks the evening version. */
@Composable
internal fun PointPictures(list: List<PointIllustration>, dark: Boolean, captionColor: Color, modifier: Modifier = Modifier) {
    if (list.isEmpty()) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        list.forEach { ill ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IllustrationPicture(ill, dark)
                Text(ill.caption, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = captionColor)
            }
        }
    }
}

/**
 * Sections 33–34 of the Rules: the picture of a point is the sign itself (33) or the marking itself (34),
 * drawn from our own art in core:art, with the caption «Мал. N». Shows nothing if there is no drawing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SignMarkingPicture(section: Int, p: PdrPoint, dark: Boolean, captionColor: Color, modifier: Modifier = Modifier) {
    if (p.note || p.excluded) return
    val caption = signMarkingCaption(section, p)
    when (section) {
        33 -> {
            val signs = remember(p.n) { p.linkedSigns() }
            if (signs.isEmpty()) return
            Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    signs.forEach { RoadSign(it.code, "${it.code} ${it.name}", Modifier.size(if (signs.size > 4) 64.dp else 88.dp)) }
                }
                Text(caption, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = captionColor)
            }
        }
        34 -> {
            val codes = remember(p.n, p.codes) { p.markingCodes() }
            if (codes.isEmpty()) return
            Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (codes.size == 1) {
                    ArtImage("Розмітка ${codes[0]}", Modifier.fillMaxWidth().aspectRatio(160f / 96f).clip(RoundedCornerShape(16.dp))) { Markings.draw(this, codes[0], dark) }
                } else {
                    MarkingGrid(codes, dark, captionColor)
                }
                Text(caption, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = captionColor)
            }
        }
    }
}

internal val MARKING_GAP = 10.dp

/** Variants of one marking side by side, two in a row, each with its number. */
@Composable
private fun MarkingGrid(codes: List<String>, dark: Boolean, captionColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(MARKING_GAP)) {
        codes.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(MARKING_GAP)) {
                row.forEach { code ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        ArtImage("Розмітка $code", Modifier.fillMaxWidth().aspectRatio(160f / 96f).clip(RoundedCornerShape(12.dp))) { Markings.draw(this, code, dark) }
                        Text(code, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = captionColor)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * «Мал. 1.1 · Знак 1.1 «Небезпечний поворот праворуч»», «Мал. 1.1 · Розмітка 1.1 (вузька суцільна лінія)»:
 * the number and the official name or description, word for word from the Rules.
 */
internal fun signMarkingCaption(section: Int, p: PdrPoint): String = when (section) {
    33 -> "Мал. ${p.n} · Знак ${p.label}" + (p.officialName?.let { " «$it»" } ?: "")
    else -> "Мал. ${p.n} · Розмітка ${p.label}" + (markingKind(p)?.let { " ($it)" } ?: "")
}

/** «вузька суцільна лінія» from «1.1 (вузька суцільна лінія) - поділяє …»; null when the Rules give no such words. */
private fun markingKind(p: PdrPoint): String? =
    Regex("""^[\d.,\s–-]+\(([^)]+)\)""").find(p.blocks.firstOrNull()?.text.orEmpty())?.groupValues?.get(1)

/** The picture itself. Flashing signals really flash, about once a second; with animations switched off they stay lit. */
@Composable
internal fun IllustrationPicture(ill: PointIllustration, dark: Boolean, modifier: Modifier = Modifier.fillMaxWidth().aspectRatio(PICTURE_RATIO)) {
    val path = "pdr/ill/${ill.file}_${if (dark) "D" else "L"}"
    val context = LocalContext.current
    val still = remember(context) { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    if (!ill.blink || still) {
        AssetPicture("$path.webp", ill.caption, modifier)
        return
    }
    val lit = rememberInfiniteTransition(label = "signal").animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = BLINK_MS
                1f at 0
                1f at 480
                0f at 560
                0f at 920
                1f at BLINK_MS
            },
        ),
        label = "lit",
    )
    Box(modifier) {
        AssetPicture("${path}_off.webp", null, Modifier.fillMaxSize())
        AssetPicture("$path.webp", ill.caption, Modifier.fillMaxSize().graphicsLayer { alpha = lit.value })
    }
}

private const val BLINK_MS = 1000

@Composable
internal fun AssetPicture(path: String, description: String?, modifier: Modifier = Modifier.fillMaxWidth().aspectRatio(PICTURE_RATIO)) {
    val context = LocalContext.current
    var bitmap by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
        }
    }
    val shape = RoundedCornerShape(16.dp)
    val box = modifier.clip(shape)
    val b = bitmap
    if (b == null) {
        Box(box.background(Color(0x14808080)))
    } else {
        Image(b, contentDescription = description, modifier = box, contentScale = ContentScale.Crop)
    }
}

