package com.znaky.feature.exam

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.component.Group
import com.znaky.core.designsystem.component.HomeBackdrop
import com.znaky.core.designsystem.component.LinkRow
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.exam.ExamRules
import com.znaky.core.model.dotted
import com.znaky.core.model.pluralForm
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * «Іспит»: everything about the exam in one tab (Maks, 2026-12-27). For the boat course the tab is «Тест»: only the
 * official questions whose answer is proven by the rules (Maks, 2026-12-27).
 */
@Composable
internal fun ExamHomeScreen(
    onStart: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSources: () -> Unit,
    onNoExam: () -> Unit,
    viewModel: ExamHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val interrupted by viewModel.interrupted.collectAsStateWithLifecycle()
    val s = state ?: return LoadingBox()
    if (!s.available) {
        // The course has too few questions for a ticket.
        LaunchedEffect(Unit) { onNoExam() }
        return LoadingBox()
    }
    ExamHome(s, interrupted, onStart, onOpenPlan, onOpenSettings, onOpenSources)
}

@Composable
internal fun ExamHome(
    s: ExamHomeState,
    interrupted: Boolean,
    onStart: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSources: () -> Unit,
) {
    val c = ZnakyTheme.colors
    val test = s.rules.partial
    Box(Modifier.fillMaxSize()) {
        HomeBackdrop.Draw(Modifier.matchParentSize())
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "title") {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (test) "Тест" else "Іспит", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                        Text("${s.vehicle.label} · ${s.vehicle.categories}", style = ZnakyType.footnote, color = c.textSecondary)
                    }
                    Icon(
                        painterResource(R.drawable.ph_gear_six), "Налаштування", tint = c.link,
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(c.surface)
                            .clickable(role = Role.Button, onClick = onOpenSettings).padding(12.dp),
                    )
                }
            }
            if (interrupted) item(key = "interrupted") { InterruptedNote(test) }
            item(key = "start") { StartCard(s.rules, onStart) }
            if (test) item(key = "partial") {
                SandNote(
                    "Це не повний іспит",
                    "У тесті лише офіційні питання, відповідь на які підтверджує пункт правил. Лоції, погоди й першої допомоги тут немає",
                )
            } else item(key = "plan") {
                Group {
                    LinkRow(
                        R.drawable.ph_calendar_blank, c.link, c.primaryTint, "План підготовки",
                        when (val days = s.daysLeft) {
                            null -> "Обрати дату"
                            0 -> "Іспит сьогодні"
                            else -> "$days ${pluralForm(days, "день", "дні", "днів")}"
                        },
                        onClick = onOpenPlan,
                    )
                }
            }
            s.bank?.let { bank ->
                item(key = "bank") {
                    Group {
                        LinkRow(
                            R.drawable.ph_info, c.link, c.primaryTint, "Питання ГСЦ МВС",
                            "Наказ ${bank.number} від ${bank.date.dotted()}", stacked = true, onClick = onOpenSources,
                        )
                    }
                }
            }
            item(key = "pastTitle") {
                Text(
                    if (test) "ПОПЕРЕДНІ ТЕСТИ" else "ПОПЕРЕДНІ ІСПИТИ", style = ZnakyType.footnote, color = c.textTertiary,
                    modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 4.dp).semantics { heading() },
                )
            }
            item(key = "past") {
                Group {
                    if (s.past.isEmpty()) Text(
                        "Результати з’являться після першого ${if (test) "тесту" else "іспиту"}", style = ZnakyType.subhead, color = c.textSecondary,
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                    )
                    s.past.forEachIndexed { i, exam ->
                        if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = c.separator)
                        PastExamRow(exam, test)
                    }
                }
            }
        }
    }
}

/** The green of «Почати вчитись» on home: the colour of a start. */
private val StartGreen = Color(0xFF4DB384)
private val StartGreenDark = Color(0xFF3F8F6B)

@Composable
private fun StartCard(rules: ExamRules, onStart: () -> Unit) {
    val c = ZnakyTheme.colors
    val large = LocalDensity.current.fontScale >= 1.3f
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp)).background(c.surface).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val art: @Composable () -> Unit = {
            Image(painterResource(if (c.isDark) R.drawable.tile_ill_exam_dark else R.drawable.tile_ill_exam), contentDescription = null, modifier = Modifier.size(72.dp))
        }
        Row(Modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // With a large phone font the picture goes above the words, which need the whole width.
            if (!large) art()
            Column(Modifier.weight(1f)) {
                if (large) art()
                Text(if (rules.partial) "Тест за правилами" else "Пробний іспит", style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text("${rules.questionCount} питань, ${rules.durationSeconds / 60} хвилин", style = ZnakyType.footnote, color = c.textSecondary)
                Text(
                    if (rules.partial) "Потрібно ${rules.minCorrectToPass} правильних" else "Допускаються ${rules.maxMistakes} помилки",
                    style = ZnakyType.footnote, color = c.textSecondary,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).background(if (c.isDark) StartGreenDark else StartGreen)
                .clickable(role = Role.Button, onClick = onStart).padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ph_play), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Text(if (rules.partial) "Почати тест" else "Почати іспит", style = ZnakyType.headline, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(start = 6.dp).weight(1f, fill = false))
        }
    }
}

/** «26 грудня, 14:05» and the result; with a large phone font the result goes under the date. */
@Composable
private fun PastExamRow(exam: PastExam, test: Boolean) {
    val c = ZnakyTheme.colors
    val large = LocalDensity.current.fontScale >= 1.3f
    val result = when {
        exam.interrupted -> "Перервано, не враховано"
        // A test is no exam, so nothing is «passed».
        test -> "${exam.correct} із ${exam.total}"
        exam.passed -> "Складено · ${exam.correct} із ${exam.total}"
        else -> "Не складено · ${exam.correct} із ${exam.total}"
    }
    val ink = if (exam.passed) c.success else c.textSecondary
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(SimpleDateFormat("d MMMM, HH:mm", Locale.forLanguageTag("uk")).format(Date(exam.finishedAtMillis)), style = ZnakyType.callout, color = c.textPrimary)
            if (large) Text(result, style = ZnakyType.footnote, color = ink)
        }
        if (!large) Text(result, style = ZnakyType.footnote, color = ink)
    }
}

/** The time of an exam cannot be followed through a restart of the phone, so that attempt is over. */
@Composable
internal fun InterruptedNote(test: Boolean = false) = SandNote(
    if (test) "Попередній тест перервано" else "Попередній іспит перервано",
    "Телефон було перезавантажено. Спробу не враховано" + if (test) "" else " в готовності",
)

@Composable
private fun SandNote(title: String, text: String) {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.sandTint)
            .padding(horizontal = 16.dp, vertical = 14.dp).semantics(mergeDescendants = true) {},
    ) {
        Text(title, style = ZnakyType.bodyStrong, color = c.sand)
        Text(text, style = ZnakyType.subhead, color = c.sand)
    }
}
