package com.znaky.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.Group
import com.znaky.core.designsystem.component.LinkRow
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.StudyAction
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.plan.StudyDay
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.model.pluralForm
import com.znaky.core.model.questionsCount
import java.time.LocalDate
import kotlin.math.roundToInt

private val MinuteChoices = listOf(15, 25, 30, 45)
private val WeekdaysFull = listOf("Понеділок", "Вівторок", "Середа", "Четвер", "П’ятниця", "Субота", "Неділя")

/** «Налаштування плану»: exam date, minutes a day, days of the week, and what they come to before saving. */
@Composable
internal fun PlanSettingsScreen(onBack: () -> Unit, viewModel: StatsViewModel = hiltViewModel()) {
    val state by viewModel.plan.collectAsStateWithLifecycle()
    val p = state ?: return LoadingBox()
    PlanSettings(p.day, onBack) { exam, plan ->
        viewModel.saveExamDate(exam)
        viewModel.savePlan(plan)
        onBack()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlanSettings(day: StudyDay, onBack: () -> Unit, onSave: (Long?, StudyPlan) -> Unit) {
    val c = ZnakyTheme.colors
    var date by rememberSaveable { mutableStateOf(day.exam) }
    var weekdays by rememberSaveable { mutableIntStateOf(day.plan.weekdays) }
    var minutes by rememberSaveable { mutableIntStateOf(day.plan.minutesPerDay) }
    var other by rememberSaveable { mutableStateOf(day.plan.minutesPerDay !in MinuteChoices) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val plan = day.plan.copy(weekdays = weekdays, minutesPerDay = minutes)
    val accent = if (c.isDark) Color(0xFFA9ACFF) else c.primary
    val large = LocalDensity.current.fontScale >= 1.3f
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = onBack) {
            Text("Налаштування плану", style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.weight(1f).semantics { heading() })
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Group {
                LinkRow(DsR.drawable.ph_calendar_blank, c.link, c.primaryTint, "Дата іспиту",
                    date?.let(LocalDate::ofEpochDay)?.let { "${it.dayMonth()} ${it.year}" } ?: "Ще невідома") { picking = true }
            }
            Block("Час на день, хв") {
                ChipRows(MinuteChoices.size + 1, perRow = if (large) 3 else 5, Modifier.selectableGroup()) { i, cell ->
                    val m = MinuteChoices.getOrNull(i)
                    if (m == null) {
                        Chip("Інше", other, cell.selectable(other, role = Role.RadioButton) { other = true })
                    } else {
                        val on = !other && minutes == m
                        Chip("$m", on, cell.selectable(on, role = Role.RadioButton) { minutes = m; other = false }
                            .semantics { contentDescription = "$m хвилин" })
                    }
                }
                if (other) {
                    Text("$minutes хв", style = ZnakyType.headline, color = c.link)
                    Slider(
                        value = minutes.toFloat(),
                        onValueChange = { minutes = (it / 5).roundToInt() * 5 },
                        valueRange = 5f..ExamPlanner.MAX_MINUTES.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = c.surfaceMuted),
                        modifier = Modifier.semantics { contentDescription = "Час на день" },
                    )
                }
            }
            Block("Дні навчання") {
                ChipRows(WeekdaysShort.size, perRow = if (large) 4 else 7) { i, cell ->
                    val on = weekdays and (1 shl i) != 0
                    Chip(WeekdaysShort[i], on, cell.toggleable(on, role = Role.Checkbox) { weekdays = weekdays xor (1 shl i) }
                        .semantics { contentDescription = WeekdaysFull[i] })
                }
                val n = plan.daysPerWeek
                if (n == 0) Text("Потрібен хоча б один день", style = ZnakyType.footnote, color = c.error)
                else Text("$n ${pluralForm(n, "заняття", "заняття", "занять")} на тиждень · ${duration(n * minutes)}", style = ZnakyType.footnote, color = c.textSecondary)
            }
            if (plan.daysPerWeek > 0) Forecast(day, plan, date) { minutes = it; other = it !in MinuteChoices }
        }
        val ready = plan.daysPerWeek > 0
        Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            if (ready) StudyAction("Зберегти план", { onSave(date, plan) })
            else Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(15.dp)).background(c.surfaceMuted)
                .semantics(mergeDescendants = true) { disabled() }.padding(10.dp), contentAlignment = Alignment.Center) {
                Text("Зберегти план", style = ZnakyType.bodyStrong, color = c.textTertiary)
            }
        }
    }
    if (picking) {
        val millis = (date ?: (day.today + 30)) * 86_400_000L
        val state = rememberDatePickerState(
            initialSelectedDateMillis = millis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis / 86_400_000L >= day.today
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = it / 86_400_000L }
                    picking = false
                }) { Text("Готово") }
            },
            dismissButton = {
                Row {
                    if (date != null) TextButton(onClick = { date = null; picking = false }) { Text("Без дати") }
                    TextButton(onClick = { picking = false }) { Text("Скасувати") }
                }
            },
        ) { DatePicker(state) }
    }
}

/** «2 год 30 хв». */
internal fun duration(minutes: Int): String = when {
    minutes < 60 -> "$minutes хв"
    minutes % 60 == 0 -> "${minutes / 60} год"
    else -> "${minutes / 60} год ${minutes % 60} хв"
}

@Composable
private fun Block(title: String, content: @Composable () -> Unit) {
    Group {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = ZnakyType.headline, color = ZnakyTheme.colors.textPrimary, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

/** Chips of one width, [perRow] in a row; the last row keeps the width of the others. */
@Composable
private fun ChipRows(count: Int, perRow: Int, modifier: Modifier = Modifier, chip: @Composable (Int, Modifier) -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        (0 until count).chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { chip(it, Modifier.weight(1f)) }
                if (row.size < perRow) Spacer(Modifier.weight((perRow - row.size).toFloat()))
            }
        }
    }
}

/** [modifier] carries the click: it goes after the shape, so the ripple stays inside. */
@Composable
private fun Chip(text: String, on: Boolean, modifier: Modifier) {
    val c = ZnakyTheme.colors
    val accent = if (c.isDark) Color(0xFFA9ACFF) else c.primary
    val ink = if (c.isDark) Color(0xFF101329) else c.onPrimary
    Box(
        Modifier.clip(RoundedCornerShape(13.dp)).background(if (on) accent else c.surfaceMuted).then(modifier)
            .heightIn(min = 48.dp).padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = ZnakyType.bodyStrong, color = if (on) ink else c.textSecondary, maxLines = 1)
    }
}

/** What the chosen time and days come to: green when everything fits before the exam. */
@Composable
private fun Forecast(day: StudyDay, plan: StudyPlan, exam: Long?, onMinutes: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    val f = ExamPlanner.forecast(day.state, plan, day.today, exam)
    val finish = f.finish?.let { LocalDate.ofEpochDay(it) }
    val fits = f.short == 0
    // Without an exam date nothing can be late; a plan longer than two years is not worth a date.
    if (!fits && exam == null) return
    val enough = if (fits || exam == null) null else ExamPlanner.minutesToCover(day.state, plan, day.today, exam, step = 5)
    val ink = if (fits) c.success else c.sand
    val year = finish?.year?.takeIf { it != LocalDate.ofEpochDay(day.today).year }?.let { " $it" }.orEmpty()
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(if (fits) c.successTint else c.sandTint).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            when {
                f.total == 0 -> "Усі питання опрацьовано"
                fits -> newQuestions(ExamPlanner.newPerDay(plan, day.state.secondsPerQuestion))
                else -> "До іспиту — ${f.covered} із ${questionsCount(f.total)}"
            },
            style = ZnakyType.bodyStrong, color = ink,
        )
        Text(
            when {
                f.total == 0 -> "Далі — повторення та пробні іспити"
                fits -> "Усі питання буде опрацьовано до ${finish?.dayMonth()}$year"
                enough != null -> "Щоб опрацювати всі, потрібно $enough хв на день"
                else -> "Щоб опрацювати всі, потрібні пізніша дата або більше днів навчання"
            },
            style = ZnakyType.subhead, color = c.textPrimary,
        )
        if (enough != null) Text("Обрати $enough хв", style = ZnakyType.bodyStrong, color = c.link,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onMinutes(enough) }.heightIn(min = 48.dp).padding(vertical = 12.dp))
    }
}

private fun newQuestions(n: Int): String = "$n ${pluralForm(n, "нове питання", "нові питання", "нових питань")} за заняття"
