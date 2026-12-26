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
import javax.inject.Inject

/**
 * The first launch asks for one thing, the vehicle. The exam date and reminders are never made up here:
 * home offers the date, and reminders are offered after the first finished lesson.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val settings: SettingsRepository,
) : ViewModel() {
    /** Survives the app being closed by the system before the choice is confirmed. */
    val vehicle: StateFlow<Vehicle> = saved.getStateFlow(KEY_VEHICLE, Vehicle.CAR)

    private val _finished = MutableStateFlow(false)
    val finished: StateFlow<Boolean> = _finished.asStateFlow()

    fun select(vehicle: Vehicle) {
        saved[KEY_VEHICLE] = vehicle
    }

    fun start() {
        val chosen = vehicle.value
        viewModelScope.launch {
            settings.setLicenseCategory(chosen.category)
            settings.setReminderOffer(true)
            // Last: until it is written, the next launch asks for the vehicle again.
            settings.setOnboardingDone(true)
            _finished.value = true
        }
    }

    private companion object {
        const val KEY_VEHICLE = "vehicle"
    }
}
