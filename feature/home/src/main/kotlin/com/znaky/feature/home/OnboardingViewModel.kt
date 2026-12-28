package com.znaky.feature.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.domain.reminder.ReminderScheduler
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.model.Vehicle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** The steps of the first launch, in order. */
enum class OnboardingStep { VEHICLE, PLAN, REMINDER }

/** The skipper course has no exam, so it has no plan either. */
internal val Vehicle.steps: List<OnboardingStep>
    get() = if (roadRules) OnboardingStep.entries else listOf(OnboardingStep.VEHICLE, OnboardingStep.REMINDER)

/**
 * The first launch asks for the vehicle, for the road also for the exam date and the minutes a day, and then for
 * the reminder. Each is saved only by the button that names it, all together at the end. Then home opens, never a test.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val settings: SettingsRepository,
    private val reminders: ReminderScheduler,
) : ViewModel() {
    /** Survives the app being closed by the system before the choice is confirmed, like the rest of the choices. */
    val vehicle: StateFlow<Vehicle> = saved.getStateFlow(KEY_VEHICLE, Vehicle.CAR)

    val step: StateFlow<OnboardingStep> = saved.getStateFlow(KEY_STEP, OnboardingStep.VEHICLE)

    /** The choice is saved: home opens. */
    private val _finished = MutableStateFlow(false)
    val finished: StateFlow<Boolean> = _finished.asStateFlow()

    private var finishing = false

    fun select(vehicle: Vehicle) {
        saved[KEY_VEHICLE] = vehicle
    }

    /** The button under the vehicles. */
    fun start() = move(1)

    /** [examDate] is null for «Без дати». */
    fun plan(examDate: LocalDate?, minutesPerDay: Int) {
        saved[KEY_EXAM_DAY] = examDate?.toEpochDay()
        saved[KEY_MINUTES] = minutesPerDay
        move(1)
    }

    fun back() = move(-1)

    private fun move(by: Int) {
        val steps = vehicle.value.steps
        saved[KEY_STEP] = steps[(steps.indexOf(step.value) + by).coerceIn(steps.indices)]
    }

    /** [reminderAt] is null for «Не зараз»; it comes only when the phone lets notifications through. */
    fun finish(reminderAt: Int?, reminderDays: Int) {
        if (finishing) return
        finishing = true
        val chosen = vehicle.value
        viewModelScope.launch {
            settings.setLicenseCategory(chosen.category)
            // After the category: the date and the plan belong to the chosen course.
            if (chosen.roadRules) {
                saved.get<Long>(KEY_EXAM_DAY)?.let { settings.setExamDate(it) }
                saved.get<Int>(KEY_MINUTES)?.let { settings.setStudyPlan(StudyPlan(minutesPerDay = it)) }
            }
            if (reminderAt != null) {
                settings.setReminderDays(reminderDays)
                settings.setReminderAt(reminderAt)
                reminders.schedule(reminderAt)
            }
            // Asked here, so home does not ask again.
            settings.setReminderOffer(false)
            // Last: until it is written, the next launch asks for the vehicle again.
            settings.setOnboardingDone(true)
            _finished.value = true
        }
    }

    private companion object {
        const val KEY_VEHICLE = "vehicle"
        const val KEY_STEP = "step"
        const val KEY_EXAM_DAY = "exam_day"
        const val KEY_MINUTES = "minutes"
    }
}
