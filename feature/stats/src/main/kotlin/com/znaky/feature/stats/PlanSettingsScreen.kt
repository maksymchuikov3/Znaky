package com.znaky.feature.stats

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.plan.ExamPlanner
import com.znaky.core.domain.repository.StudyPlan
import java.time.LocalDate

/** «Мій план»: exam date, study days a week, minutes a day, and what the plan works out to. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlanSettingsScreen(onBack: () -> Unit, viewModel: StatsViewModel = hiltViewModel()) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val p = profile ?: return LoadingBox()
    val c = ZnakyTheme.colors
    var date by rememberSaveable { mutableStateOf(p.examDate?.toEpochDay()) }
    var days by rememberSaveable { mutableIntStateOf(p.plan.daysPerWeek) }
    var minutes by rememberSaveable { mutableIntStateOf(p.plan.minutesPerDay.coerceIn(10, 60)) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now().toEpochDay()
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { TopBar(onBack = onBack, backLabel = "Профіль") }
            item {
                Text("Налаштування плану", style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() })
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface)
                        .clickable(role = Role.Button) { picking = true }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(c.redTint), contentAlignment = Alignment.Center) {
                        Icon(painterResource(DsR.drawable.ph_calendar_check), contentDescription = null, tint = c.red, modifier = Modifier.size(24.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Дата іспиту", style = ZnakyType.subhead, color = c.textSecondary)
                        Text(
                            date?.let { LocalDate.ofEpochDay(it) }?.let { "${it.dayOfMonth} ${MonthsGen[it.monthValue - 1]} ${it.year}" } ?: "Не вибрано",
                            style = ZnakyType.headline,
                            color = c.textPrimary,
                        )
                    }
                    Text("змінити", style = ZnakyType.footnote, color = c.link)
                }
            }
            item { Label("Скільки днів на тиждень") }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (3..7).forEach { d ->
                        val on = d == days
                        Box(
                            Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(14.dp)).background(if (on) c.primary else c.surface)
                                .selectable(on, role = Role.RadioButton) { days = d },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$d", style = ZnakyType.headline, color = if (on) c.onPrimary else c.textPrimary)
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 6.dp)) {
                    Text("ЧАС НА ДЕНЬ", style = ZnakyType.footnote, color = c.textTertiary, modifier = Modifier.weight(1f))
                    Text("$minutes хв", style = ZnakyType.footnote, color = c.textPrimary)
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Slider(
                        value = minutes.toFloat(),
                        onValueChange = { minutes = (it / 5).toInt() * 5 },
                        valueRange = 10f..60f,
                        steps = 9,
                        colors = SliderDefaults.colors(thumbColor = c.primary, activeTrackColor = c.primary, inactiveTrackColor = c.surfaceMuted),
                    )
                    Row {
                        Text("10 хв", style = ZnakyType.caption, color = c.textTertiary, modifier = Modifier.weight(1f))
                        Text("60 хв", style = ZnakyType.caption, color = c.textTertiary)
                    }
                }
            }
            item {
                val plan = StudyPlan(days, minutes)
                val remaining = (p.totalQuestions - p.answered).coerceAtLeast(0)
                val perDay = ExamPlanner.newPerDay(remaining, today, date, plan)
                val newDays = ExamPlanner.newQuestionDays(today, date, plan)
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(painterResource(DsR.drawable.ph_sparkle), contentDescription = null, tint = c.success, modifier = Modifier.size(20.dp))
                        Text("Щоб встигнути до іспиту", style = ZnakyType.headline, color = c.textPrimary)
                    }
                    when {
                        remaining == 0 -> Text("Усі питання пройдено. Далі — повторення та пробні іспити.", color = c.textPrimary)
                        date == null -> Text("Оберіть дату іспиту для розрахунку.", color = c.textPrimary)
                        else -> {
                            val needed = (perDay * 6 + 4) / 5
                            if (newDays > 0) {
                                Text("Нових питань на день · $perDay", style = ZnakyType.bodyStrong, color = c.textPrimary)
                                Text("Днів на нові питання · $newDays", color = c.textSecondary)
                                Text("Днів на пробні іспити · ${ExamPlanner.MOCK_DAYS}", color = c.textSecondary)
                                Text("Орієнтир · 1,2 хв на питання без повторень", style = ZnakyType.footnote, color = c.textSecondary)
                            }
                            if (newDays == 0 || needed > minutes) {
                                val option = (days..7).firstNotNullOfOrNull { d ->
                                    val candidate = StudyPlan(d, minutes)
                                    val count = ExamPlanner.newQuestionDays(today, date, candidate)
                                    val required = ((ExamPlanner.newPerDay(remaining, today, date, candidate) * 6 + 24) / 25) * 5
                                    if (count > 0 && required <= 60) d to maxOf(minutes, required) else null
                                }
                                Text(if (newDays == 0) "Не залишилось днів для нових питань." else "За планом — $minutes хв, потрібно близько $needed хв.",
                                    style = ZnakyType.subhead, color = c.sand)
                                if (option == null) {
                                    Text("Навіть за 60 хв на день можна не встигнути. Перегляньте дату іспиту.", color = c.textSecondary)
                                } else {
                                    Text("Підібрати оптимальний план · ${option.first} дн. × ${option.second} хв",
                                        style = ZnakyType.bodyStrong, color = c.link,
                                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                                            days = option.first
                                            minutes = option.second
                                        }.padding(vertical = 14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 54.dp).clip(CircleShape).background(c.primary)
                .clickable(role = Role.Button) {
                    viewModel.saveExamDate(date)
                    viewModel.savePlan(StudyPlan(days, minutes))
                    onBack()
                },
            contentAlignment = Alignment.Center,
        ) {
            Text("Зберегти план", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = c.onPrimary)
        }
    }
    if (picking) {
        val millis = (date ?: (today + 30)) * 86_400_000L
        val state = rememberDatePickerState(
            initialSelectedDateMillis = millis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis / 86_400_000L >= today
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
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Скасувати") } },
        ) { DatePicker(state) }
    }
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), style = ZnakyType.footnote, color = ZnakyTheme.colors.textTertiary, modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 6.dp))
}
