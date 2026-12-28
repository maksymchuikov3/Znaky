package com.znaky.feature.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.model.Vehicle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * The first launch asks for the vehicle and then, for the road, for the exam date. The date is saved only by the
 * button that names it. Then home opens, never a test. Reminders are offered after the first finished lesson.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val settings: SettingsRepository,
) : ViewModel() {
    /** Survives the app being closed by the system before the choice is confirmed. */
    val vehicle: StateFlow<Vehicle> = saved.getStateFlow(KEY_VEHICLE, Vehicle.CAR)

    /** The second step, «Дата іспиту», is open. */
    val askDate: StateFlow<Boolean> = saved.getStateFlow(KEY_ASK_DATE, false)

    /** The choice is saved: home opens. */
    private val _finished = MutableStateFlow(false)
    val finished: StateFlow<Boolean> = _finished.asStateFlow()

    private var finishing = false

    fun select(vehicle: Vehicle) {
        saved[KEY_VEHICLE] = vehicle
    }

    /** The button under the vehicles. The skipper course has no exam date. */
    fun start() {
        if (vehicle.value.roadRules) saved[KEY_ASK_DATE] = true else finish(null)
    }

    fun back() {
        saved[KEY_ASK_DATE] = false
    }

    /** [examDate] is null for «Без дати». */
    fun finish(examDate: LocalDate?) {
        if (finishing) return
        finishing = true
        val chosen = vehicle.value
        viewModelScope.launch {
            settings.setLicenseCategory(chosen.category)
            // After the category: the date belongs to the chosen course.
            if (examDate != null) settings.setExamDate(examDate.toEpochDay())
            settings.setReminderOffer(true)
            // Last: until it is written, the next launch asks for the vehicle again.
            settings.setOnboardingDone(true)
            _finished.value = true
        }
    }

    private companion object {
        const val KEY_VEHICLE = "vehicle"
        const val KEY_ASK_DATE = "ask_date"
    }
}
