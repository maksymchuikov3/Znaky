package com.znaky.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.domain.reminder.ReminderScheduler
import com.znaky.core.domain.repository.ExamHorizon
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.domain.repository.firstWeekdays
import com.znaky.core.model.LicenseCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class OnboardingState(
    /** 0 = welcome, 1 = category, 2 = exam date, 3 = reminder. */
    val step: Int = 0,
    val category: LicenseCategory = LicenseCategory.B,
    val horizon: ExamHorizon = ExamHorizon.MONTH,
    val reminderHour: Int = 19,
    /** Indexes 0 = Monday … 6 = Sunday. */
    val reminderDays: Set<Int> = setOf(0, 1, 2, 3, 4),
    val examAlert: Boolean = true,
    val eveningReview: Boolean = false,
    val finished: Boolean = false,
)

/** Daily minutes and study days per week the plan suggests for an exam [ExamHorizon]. */
internal fun ExamHorizon.plan(): Pair<Int, Int> = when (this) {
    ExamHorizon.TWO_WEEKS -> 40 to 6
    ExamHorizon.MONTH -> 25 to 5
    ExamHorizon.TWO_MONTHS -> 15 to 5
    ExamHorizon.UNKNOWN -> 20 to 5
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val reminders: ReminderScheduler,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    /** The boat course has no exam, so its date is not asked. */
    fun next() = _state.update { it.copy(step = (it.step + if (it.step == 1 && it.category.isWater) 2 else 1).coerceAtMost(3)) }

    fun back() = _state.update { it.copy(step = (it.step - if (it.step == 3 && it.category.isWater) 2 else 1).coerceAtLeast(0)) }

    fun selectCategory(category: LicenseCategory) = _state.update { it.copy(category = category) }

    fun selectHorizon(horizon: ExamHorizon) = _state.update { it.copy(horizon = horizon) }

    fun selectHour(hour: Int) = _state.update { it.copy(reminderHour = hour) }

    /** Keeps at least one day on, otherwise the reminder would never fire. */
    fun toggleDay(day: Int) = _state.update {
        val days = if (day in it.reminderDays) it.reminderDays - day else it.reminderDays + day
        if (days.isEmpty()) it else it.copy(reminderDays = days)
    }

    fun setExamAlert(on: Boolean) = _state.update { it.copy(examAlert = on) }

    fun setEveningReview(on: Boolean) = _state.update { it.copy(eveningReview = on) }

    /** Saves the choices; [remind] turns the daily reminder on at the chosen hour. */
    fun finish(remind: Boolean) {
        val s = _state.value
        viewModelScope.launch {
            settings.setLicenseCategory(s.category)
            settings.setExamHorizon(s.horizon)
            // The home banner and the profile calendar count down to this date.
            settings.setExamDate(s.horizon.days?.takeIf { !s.category.isWater }?.let { LocalDate.now().plusDays(it.toLong()).toEpochDay() })
            val (minutes, days) = s.horizon.plan()
            settings.setStudyPlan(StudyPlan(weekdays = firstWeekdays(days), minutesPerDay = minutes))
            val hour = if (remind) s.reminderHour else null
            settings.setReminderHour(hour)
            settings.setReminderDays(s.reminderDays.fold(0) { mask, d -> mask or (1 shl d) })
            settings.setExamAlert(s.examAlert)
            settings.setEveningReview(remind && s.eveningReview)
            reminders.schedule(hour)
            reminders.scheduleEvening(remind && s.eveningReview)
            settings.setOnboardingDone(true)
            _state.update { it.copy(finished = true) }
        }
    }
}
