package com.znaky.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.znaky.core.designsystem.R
import com.znaky.core.model.KeyDetail
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.znaky.core.art.Officer
import com.znaky.core.art.OfficerScheme
import com.znaky.core.art.RoadSigns
import com.znaky.core.art.Street
import com.znaky.core.designsystem.art.ArtImage
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.model.Answer
import com.znaky.core.model.Question
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AnswerState { NEUTRAL, SELECTED, CORRECT, WRONG }

@Composable
fun AnswerOption(
    index: Int,
    text: String,
    state: AnswerState,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Why the answer is right or wrong, once the result is shown: see [shownReason]. */
    reason: String? = null,
) {
    val c = ZnakyTheme.colors
    val (frame, fill) = when (state) {
        AnswerState.NEUTRAL -> null to c.surface
        AnswerState.SELECTED -> c.primary to c.primaryTint
        AnswerState.CORRECT -> c.success to c.successTint
        AnswerState.WRONG -> c.error to c.errorTint
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .optionFrame(frame, c.separator, fill)
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics {
                selected = state != AnswerState.NEUTRAL
                stateDescription = when (state) {
                    AnswerState.CORRECT -> "Правильна відповідь"
                    AnswerState.WRONG -> "Неправильна відповідь"
                    AnswerState.SELECTED -> "Вибрано"
                    AnswerState.NEUTRAL -> ""
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = if (reason == null) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (state) {
            AnswerState.CORRECT -> StatusBadge(Icons.Rounded.Check, c.success)
            AnswerState.WRONG -> StatusBadge(Icons.Rounded.Close, c.error)
            AnswerState.SELECTED -> NumberBadge("${index + 1}", c.primary, c.onPrimary)
            AnswerState.NEUTRAL -> NumberBadge("${index + 1}", c.surfaceMuted, c.textSecondary)
        }
        Column(Modifier.weight(1f)) {
            // The state in words, not in colour alone; TalkBack has it from the state description.
            val word = when (state) {
                AnswerState.CORRECT -> "ПРАВИЛЬНО" to c.success
                AnswerState.WRONG -> "ПОМИЛКА" to c.error
                else -> null
            }
            word?.let { (label, color) -> Text(label, style = ZnakyType.caption, color = color, modifier = Modifier.clearAndSetSemantics { }) }
            Text(text, style = ZnakyType.callout.copy(fontWeight = ZnakyType.bodyStrong.fontWeight), color = c.textPrimary)
            reason?.let { AnswerReason(it) }
        }
    }
}

@Composable
private fun StatusBadge(icon: ImageVector, color: Color) {
    Box(Modifier.size(26.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = ZnakyTheme.colors.surface, modifier = Modifier.size(16.dp))
    }
}

/** Which state an answer is in, given what the user picked and whether the result is shown. */
fun answerState(question: Question, answer: Answer, selectedAnswerId: String?, revealed: Boolean): AnswerState = when {
    revealed && answer.id == question.correctAnswerId -> AnswerState.CORRECT
    revealed && answer.id == selectedAnswerId -> AnswerState.WRONG
    !revealed && answer.id == selectedAnswerId -> AnswerState.SELECTED
    else -> AnswerState.NEUTRAL
}

/** The reason belongs to the right and the chosen answer after the result; before it nothing hints at either. */
fun shownReason(question: Question, answer: Answer, state: AnswerState): String? =
    if (state == AnswerState.CORRECT || state == AnswerState.WRONG) question.reasonFor(answer.id) else null

/** Question text, optional picture and the answers. */
@Composable
fun QuestionContent(
    question: Question,
    selectedAnswerId: String?,
    revealed: Boolean,
    onAnswer: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = !revealed,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(question.text, style = ZnakyType.headline.copy(lineHeight = ZnakyType.body.lineHeight), color = ZnakyTheme.colors.textPrimary)
        question.imageAsset?.let { QuestionImage(it) }
        question.answers.forEachIndexed { i, answer ->
            AnswerOption(
                index = i,
                text = answer.text,
                state = answerState(question, answer, selectedAnswerId, revealed),
                enabled = enabled,
                onClick = { onAnswer(answer.id) },
            )
        }
    }
}

/**
 * The picture of a question: a bundled bitmap path, or drawn art —
 * `art:sign:<code>` for a road sign, `art:scene:crossroads|crossroads-light|officer` for a street scene.
 */
@Composable
fun QuestionImage(
    path: String,
    modifier: Modifier = Modifier,
    /** Marked on the photo, with its enlarged fragment under it. */
    detail: KeyDetail? = null,
) {
    if (!path.startsWith("art:")) {
        AssetImage(path, detail = detail)
        return
    }
    val c = ZnakyTheme.colors
    val parts = path.split(':')
    val kind = parts.getOrNull(1)
    val name = parts.getOrNull(2).orEmpty()
    if (kind == "officer") {
        // «art:officer:<pose>:<approaches>»: the crossroads from above, without the answer drawn in.
        val focus = parts.getOrNull(3) ?: "S"
        Box(modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(18.dp)).background(c.surface), contentAlignment = Alignment.Center) {
            ArtImage("Перехрестя з регулювальником, вигляд згори", Modifier.size(230.dp)) {
                OfficerScheme.draw(this, name, focus, answers = false, dark = c.isDark)
            }
            ArtImage("Регулювальник", Modifier.align(Alignment.BottomStart).padding(8.dp).size(52.dp, 88.dp)) { Officer.pose(this, name) }
        }
        return
    }
    if (kind == "sign") {
        Box(
            modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(18.dp)).background(c.surface),
            contentAlignment = Alignment.Center,
        ) {
            ArtImage("Знак $name", Modifier.size(120.dp)) { RoadSigns.draw(this, name) }
        }
    } else {
        Box(modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
            ArtImage("Перехрестя", Modifier.fillMaxSize()) {
                Street.crossroads(this, c.isDark, zebra = name == "crossroads")
                if (name == "crossroads-light") Street.trafficLight(this, 62f, 62f, lit = 2)
                if (name == "crossroads") Street.mainRoadSign(this, 38f, 64f)
            }
            if (name == "officer") ArtImage("Регулювальник", Modifier.size(60.dp, 94.dp)) { Officer.draw(this, armsOut = true, t = 0f) }
        }
    }
}

/** Decodes the bundled picture off the main thread so scrolling stays smooth. */
@Composable
private fun AssetImage(path: String, examPrompt: String? = null, detail: KeyDetail? = null) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                // Cap the decoded size so a long scroll through picture questions stays light on memory.
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= 1600) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.assets.open(path).use { BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    // A redrawn copy (vector traced 1:1 from the official picture) exists only for flat graphics: signs, plates, icons.
    val redrawn by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val name = path.substringAfterLast('/').substringBeforeLast('.')
                context.assets.open("content/img-hd/$name.webp").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    val c = ZnakyTheme.colors
    var zoomed by remember { mutableStateOf(false) }
    if (zoomed) bitmap?.let { ZoomDialog(redrawn ?: it, original = if (redrawn != null) it else null) { zoomed = false } }
    val source = redrawn ?: bitmap
    val inline = examPrompt != null && source != null && source.width.toFloat() / source.height in 0.65f..1.36f &&
        (redrawn != null || source.width < SMALL_ORIGINAL_PX || path.substringAfterLast('/').startsWith("sm_"))
    if (examPrompt != null && !inline) ExamTitle(examPrompt)
    if (inline && source != null && examPrompt != null) {
        ExamSignRow(examPrompt) {
            Image(source, "Ілюстрація до питання", modifier = Modifier.size(100.dp).clip(RoundedCornerShape(14.dp))
                .background(Color.White).clickable(role = Role.Button, onClickLabel = "Збільшити") { zoomed = true }.padding(6.dp),
                contentScale = ContentScale.Fit, filterQuality = FilterQuality.High)
        }
        return
    }
    source?.let {
        val small = redrawn == null && it.width < SMALL_ORIGINAL_PX
        if (redrawn != null || small || path.substringAfterLast('/').startsWith("sm_")) {
            // Signs, plates and other flat graphics sit on a compact white card that hugs the picture (the originals
            // are drawn on white), centred, never across the whole screen: at most SIGN_CARD_HEIGHT tall. A small
            // original gets a definite size of up to SMALL_MAX_SCALE× its pixels, enlarged once with a sharp filter;
            // without it Compose showed it at 1× (a ~100 px picture as a tiny stamp). Tapping a sign does nothing.
            val density = LocalDensity.current
            val picture = if (small) {
                val scale = minOf(SMALL_MAX_SCALE, with(density) { SIGN_CARD_HEIGHT.toPx() } / it.height)
                Modifier.widthIn(max = with(density) { (it.width * scale).toDp() }).aspectRatio(it.width.toFloat() / it.height)
            } else {
                Modifier.heightIn(max = SIGN_CARD_HEIGHT)
            }
            var widthPx by remember { mutableStateOf(0) }
            val sharp by produceState<ImageBitmap?>(null, it, widthPx, small) {
                value = null
                value = if (!small || widthPx == 0) null else withContext(Dispatchers.Default) { runCatching { sharpen(it, widthPx) }.getOrNull() }
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White)
                        .border(1.dp, c.separator, RoundedCornerShape(16.dp)).padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = sharp ?: it,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        filterQuality = FilterQuality.High,
                        modifier = picture.onSizeChanged { s -> widthPx = s.width },
                    )
                }
            }
        } else {
            // Enlarge the original once to the real on-screen width with a sharp filter instead of letting the GPU
            // stretch it bilinearly; the shown picture then maps 1:1 to screen pixels.
            var widthPx by remember { mutableStateOf(0) }
            val sharp by produceState<ImageBitmap?>(null, it, widthPx) {
                value = null
                value = if (widthPx == 0) null else withContext(Dispatchers.Default) { runCatching { sharpen(it, widthPx) }.getOrNull() }
            }
            QuestionPhoto(it, sharp, detail, onZoom = { zoomed = true }, onWidth = { px -> widthPx = px })
        }
    }
}

/** A photo across the whole width; [sharp] is the same one enlarged to it. [detail] is marked over it and shown closer below. */
@Composable
fun QuestionPhoto(photo: ImageBitmap, sharp: ImageBitmap?, detail: KeyDetail?, onZoom: () -> Unit, onWidth: (Int) -> Unit = {}) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // One target for the whole photo: the sign in the corner only shows that it can be enlarged.
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .clickable(role = Role.Button, onClickLabel = "Збільшити") { onZoom() }
                .semantics { contentDescription = "Фото до питання" },
        ) {
            Image(
                bitmap = sharp ?: photo,
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxWidth().onSizeChanged { onWidth(it.width) },
            )
            if (detail != null) Canvas(Modifier.matchParentSize()) { spotlight(Offset(detail.x * size.width, detail.y * size.height), detail.radius * size.width) }
            Box(
                Modifier.align(Alignment.BottomEnd).padding(8.dp).size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(R.drawable.ph_arrows_out_simple), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
        }
        if (detail != null) DetailFragment(photo, detail)
    }
}

/** Everything but the circle around [center] goes darker; the picture under it is not changed. */
fun DrawScope.spotlight(center: Offset, radius: Float, strength: Float = 1f) {
    val shade = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(Rect(Offset.Zero, size))
        addOval(Rect(center, radius))
    }
    drawPath(shade, Color.Black.copy(alpha = 0.5f * strength))
    drawCircle(SpotRing.copy(alpha = strength), radius, center, style = Stroke(3.dp.toPx()))
}

private val SpotRing = Color(0xFFFFB347)

/** The place around the detail, twice as close or closer. */
@Composable
private fun DetailFragment(photo: ImageBitmap, detail: KeyDetail) {
    Canvas(
        Modifier.fillMaxWidth().aspectRatio(FRAGMENT_RATIO).clip(RoundedCornerShape(18.dp)).border(2.dp, SpotRing, RoundedCornerShape(18.dp))
            .semantics { contentDescription = "Збільшений фрагмент фото" },
    ) {
        val w = (photo.width * detail.radius * 5f).coerceAtMost(minOf(photo.width.toFloat(), photo.height * FRAGMENT_RATIO))
        val h = w / FRAGMENT_RATIO
        val left = (photo.width * detail.x - w / 2).coerceIn(0f, photo.width - w)
        val top = (photo.height * detail.y - h / 2).coerceIn(0f, photo.height - h)
        drawImage(
            photo, IntOffset(left.toInt(), top.toInt()), IntSize(w.toInt(), h.toInt()),
            dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.High,
        )
    }
}

private const val FRAGMENT_RATIO = 2.4f

/** After the answer: the button that marks the detail, then its name and the point of the Rules. */
@Composable
fun KeyDetailBlock(detail: KeyDetail, shown: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val c = ZnakyTheme.colors
    if (!shown) {
        ZButton("Показати важливу деталь", onToggle, modifier.fillMaxWidth(), ButtonKind.Tinted, ImageVector.vectorResource(R.drawable.ph_magnifying_glass))
        return
    }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Важлива деталь: ${detail.title}", style = ZnakyType.bodyStrong, color = c.textPrimary)
        RuleQuoteBlock(RuleQuote(ruleLabel(detail.point), detail.quote, null, null))
        ZButton("Прибрати позначку", onToggle, Modifier.fillMaxWidth(), ButtonKind.Tinted)
    }
}

/** Originals narrower than this are shown on a card instead of across the full width. */
private const val SMALL_ORIGINAL_PX = 360

/** Largest enlargement of a small original on its card. */
private const val SMALL_MAX_SCALE = 3f

/** Largest height of a sign picture on its card. */
private val SIGN_CARD_HEIGHT = 170.dp

/** The picture enlarged with [SharpUpscale] to [widthPx], or the original when it is already wide enough. */
private fun sharpen(image: ImageBitmap, widthPx: Int): ImageBitmap {
    val src = image.asAndroidBitmap()
    val (dw, dh) = SharpUpscale.targetSize(src.width, src.height, widthPx) ?: return image
    val pixels = IntArray(src.width * src.height)
    src.getPixels(pixels, 0, src.width, 0, 0, src.width, src.height)
    val out = SharpUpscale.upscale(pixels, src.width, src.height, dw, dh)
    return Bitmap.createBitmap(out, dw, dh, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** Full-screen view of a picture: pinch to zoom, drag to move, tap outside to close. */
@Composable
private fun ZoomDialog(bitmap: ImageBitmap, original: ImageBitmap? = null, onClose: () -> Unit) {
    var showOriginal by remember { mutableStateOf(false) }
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        com.znaky.core.designsystem.theme.SystemBarIcons(Color.Black)
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f)).clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = if (showOriginal && original != null) original else bitmap,
                contentDescription = "Збільшене зображення",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            offset = if (scale == 1f) Offset.Zero else offset + pan
                        }
                    }
                    .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
            )
            if (original != null) {
                // The official picture stays one tap away: the redrawn copy is only a sharper version of it.
                Text(
                    if (showOriginal) "Чітка версія" else "Оригінал ГСЦ",
                    style = ZnakyType.callout,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable { showOriginal = !showOriginal }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun ExamTitle(text: String) {
    Text(text, style = ZnakyType.headline.copy(lineHeight = ZnakyType.body.lineHeight), color = ZnakyTheme.colors.textPrimary)
}

@Composable
private fun ExamSignRow(text: String, sign: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ZnakyTheme.colors.primaryTint).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { ExamTitle(text) }
        sign()
    }
}

/** Selection remains provisional until the exam footer commits it. */
@Composable
fun ExamQuestionContent(question: Question, choice: String?, select: (String) -> Unit) {
    val c = ZnakyTheme.colors
    val path = question.imageAsset
    val compact = question.text.length <= 80 && LocalDensity.current.fontScale <= 1.25f &&
        androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 340
    when {
        compact && path != null && !path.startsWith("art:") -> AssetImage(path, question.text)
        compact && path != null && path.startsWith("art:sign:") -> ExamSignRow(question.text) {
            ArtImage("Знак", Modifier.size(96.dp)) { RoadSigns.draw(this, path.substringAfterLast(':')) }
        }
        else -> {
            ExamTitle(question.text)
            if (path != null) QuestionImage(path)
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface)) {
        question.answers.forEachIndexed { index, answer ->
            val picked = choice == answer.id
            if (index != 0) HorizontalDivider(color = c.separator)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 58.dp)
                    .background(if (picked) c.primaryTint else c.surface)
                    .selectable(picked, role = Role.RadioButton) { select(answer.id) }
                    .padding(horizontal = 10.dp, vertical = 15.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(if (picked) c.primary else c.surfaceMuted),
                    contentAlignment = Alignment.Center) {
                    Text("${index + 1}", style = ZnakyType.footnote, color = if (picked) c.onPrimary else c.textSecondary)
                }
                Text(answer.text, style = ZnakyType.body, color = c.textPrimary, modifier = Modifier.weight(1f))
                RadioButton(selected = picked, onClick = null, colors = RadioButtonDefaults.colors(
                    selectedColor = c.primary, unselectedColor = c.textTertiary))
            }
        }
    }
}
