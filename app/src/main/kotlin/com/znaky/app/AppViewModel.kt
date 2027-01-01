package com.znaky.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.znaky.core.domain.backup.ProgressBackup
import com.znaky.core.domain.exam.ExamAttempts
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.repository.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Decides the first screen (onboarding on the first launch, home afterwards) and the app colours. */
@HiltViewModel
class AppViewModel @Inject constructor(settings: SettingsRepository, private val attempts: ExamAttempts, backup: ProgressBackup) : ViewModel() {
    init {
        viewModelScope.launch { backup.onAppStart() }
    }

    /** An exam was going on when the system closed the app. */
    suspend fun hasRunningExam(): Boolean = attempts.hasRunning()

    val onboardingDone: StateFlow<Boolean?> = settings.onboardingDone
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The boat course has a test by the rules, not the whole exam: its tab is «Тест». */
    val onlyTest: StateFlow<Boolean> = settings.licenseCategory.map { it.isWater }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val explanationVoice: StateFlow<Boolean> = settings.explanationVoice
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val themeMode: StateFlow<ThemeMode> = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.LIGHT)
}
