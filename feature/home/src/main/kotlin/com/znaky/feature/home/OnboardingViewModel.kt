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
 * The first launch asks only for the vehicle. The exam date and the reminder are offered on home after the first
 * lessons, so nothing stands before them.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val settings: SettingsRepository,
) : ViewModel() {
    /** Survives the app being closed by the system before the choice is confirmed. */
    val vehicle: StateFlow<Vehicle> = saved.getStateFlow(KEY_VEHICLE, Vehicle.CAR)

    /** The choice is saved: home opens. */
    private val _finished = MutableStateFlow(false)
    val finished: StateFlow<Boolean> = _finished.asStateFlow()

    private var finishing = false

    fun select(vehicle: Vehicle) {
        saved[KEY_VEHICLE] = vehicle
    }

    /** The button under the vehicles. */
    fun start() {
        if (finishing) return
        finishing = true
        val chosen = vehicle.value
        viewModelScope.launch {
            settings.setLicenseCategory(chosen.category)
            // The skipper course has no exam, so it has no plan either.
            settings.setPlanOffer(chosen.roadRules)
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
