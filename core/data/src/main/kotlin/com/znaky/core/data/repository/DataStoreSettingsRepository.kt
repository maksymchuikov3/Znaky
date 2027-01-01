package com.znaky.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.znaky.core.domain.repository.ALL_DAYS_MASK
import com.znaky.core.domain.repository.DEFAULT_EVENING_AT
import com.znaky.core.domain.repository.DEFAULT_REMINDER_AT
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.repository.StudyPlan
import com.znaky.core.domain.repository.ThemeMode
import com.znaky.core.domain.repository.firstWeekdays
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.Vehicle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {
    private val categoryKey = CATEGORY_KEY
    private val onboardingKey = booleanPreferencesKey("onboarding_done")
    private val reminderKey = intPreferencesKey("reminder_hour")
    private val reminderAtKey = intPreferencesKey("reminder_at")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val reminderDaysKey = intPreferencesKey("reminder_days")
    private val examAlertKey = booleanPreferencesKey("exam_alert")
    private val eveningKey = booleanPreferencesKey("evening_review")
    private val eveningAtKey = intPreferencesKey("evening_at")
    private val explanationVoiceKey = booleanPreferencesKey("explanation_voice")
    private val planOfferKey = booleanPreferencesKey("plan_offer")
    private val reminderOfferKey = booleanPreferencesKey("reminder_offer")

    override val licenseCategory: Flow<LicenseCategory> = dataStore.data.map { it.category }.distinctUntilChanged()

    override suspend fun setLicenseCategory(category: LicenseCategory) {
        dataStore.edit { it[categoryKey] = category.name }
    }

    override val onboardingDone: Flow<Boolean> = dataStore.data.map { it[onboardingKey] ?: false }

    override suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { it[onboardingKey] = done }
    }

    /** Up to 0.1.56 only the hour was saved. It still says whether the reminder is on: -1 when off. */
    private val Preferences.reminderAt: Int?
        get() = this[reminderKey]?.takeIf { it in 0..23 }?.let { hour -> this[reminderAtKey]?.takeIf { it / 60 == hour } ?: (hour * 60) }

    override val reminderAt: Flow<Int?> = dataStore.data.map { it.reminderAt }

    override suspend fun setReminderAt(minuteOfDay: Int?) {
        dataStore.edit {
            (minuteOfDay ?: it.reminderAt)?.let { at -> it[reminderAtKey] = at }
            it[reminderKey] = minuteOfDay?.div(60) ?: -1
        }
    }

    override val lastReminderAt: Flow<Int> = dataStore.data.map { it[reminderAtKey]?.takeIf(::isMinuteOfDay) ?: DEFAULT_REMINDER_AT }

    override val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        prefs[themeKey]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.LIGHT
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[themeKey] = mode.name }
    }

    override val legacyCourse: Flow<Vehicle> = dataStore.data.map { prefs ->
        Vehicle.entries.firstOrNull { it.key == prefs[LEGACY_COURSE_KEY] } ?: Vehicle.CAR
    }

    /** Of the chosen course; stored as -1 when removed. */
    override val examDate: Flow<Long?> = dataStore.data.map { prefs -> prefs[examDateKey(prefs.category.vehicle)]?.takeIf { it > 0 } }

    override suspend fun setExamDate(epochDay: Long?) {
        dataStore.edit {
            it[examDateKey(it.category.vehicle)] = epochDay ?: -1L
            it[examDateCheckedKey(it.category.vehicle)] = true
        }
    }

    override val examDateUnchecked: Flow<Boolean> = dataStore.data.map { prefs ->
        val v = prefs.category.vehicle
        (prefs[examDateKey(v)] ?: 0) > 0 && prefs[examDateCheckedKey(v)] != true
    }

    override suspend fun confirmExamDate() {
        dataStore.edit { it[examDateCheckedKey(it.category.vehicle)] = true }
    }

    override val planOffer: Flow<Boolean> = dataStore.data.map { it[planOfferKey] ?: false }

    override suspend fun setPlanOffer(pending: Boolean) {
        dataStore.edit { it[planOfferKey] = pending }
    }

    override val reminderOffer: Flow<Boolean> = dataStore.data.map { it[reminderOfferKey] ?: false }

    override suspend fun setReminderOffer(pending: Boolean) {
        dataStore.edit { it[reminderOfferKey] = pending }
    }

    override val studyPlan: Flow<StudyPlan> = dataStore.data.map { prefs ->
        val v = prefs.category.vehicle
        StudyPlan(
            // Up to 0.1.54 only the number of days was saved, counted from Monday.
            weekdays = prefs[planWeekdaysKey(v)]?.and(ALL_DAYS_MASK)?.takeIf { it != 0 } ?: firstWeekdays(prefs[planDaysKey(v)] ?: 6),
            minutesPerDay = (prefs[planMinutesKey(v)] ?: 25).coerceIn(5, 120),
            extraDays = prefs[planExtraDaysKey(v)].orEmpty().mapNotNullTo(HashSet()) { it.toLongOrNull() },
            keptAfterMissed = prefs[planKeptKey(v)],
        )
    }

    override suspend fun setStudyPlan(plan: StudyPlan) {
        dataStore.edit {
            val v = it.category.vehicle
            if (plan.daysPerWeek > 0) it[planWeekdaysKey(v)] = plan.weekdays and ALL_DAYS_MASK
            it[planMinutesKey(v)] = plan.minutesPerDay.coerceIn(5, 120)
            it[planExtraDaysKey(v)] = plan.extraDays.mapTo(HashSet()) { day -> day.toString() }
            val kept = plan.keptAfterMissed
            if (kept == null) it.remove(planKeptKey(v)) else it[planKeptKey(v)] = kept
        }
    }

    override val reminderDays: Flow<Int> = dataStore.data.map { (it[reminderDaysKey] ?: ALL_DAYS_MASK) and ALL_DAYS_MASK }

    override suspend fun setReminderDays(mask: Int) {
        dataStore.edit { it[reminderDaysKey] = mask and ALL_DAYS_MASK }
    }

    override val examAlert: Flow<Boolean> = dataStore.data.map { it[examAlertKey] ?: true }

    override suspend fun setExamAlert(on: Boolean) {
        dataStore.edit { it[examAlertKey] = on }
    }

    override val eveningReview: Flow<Boolean> = dataStore.data.map { it[eveningKey] ?: false }

    override suspend fun setEveningReview(on: Boolean) {
        dataStore.edit { it[eveningKey] = on }
    }

    override val eveningAt: Flow<Int> = dataStore.data.map { it[eveningAtKey]?.takeIf(::isMinuteOfDay) ?: DEFAULT_EVENING_AT }

    override suspend fun setEveningAt(minuteOfDay: Int) {
        dataStore.edit { it[eveningAtKey] = minuteOfDay }
    }

    override val explanationVoice: Flow<Boolean> = dataStore.data.map { it[explanationVoiceKey] ?: false }

    override suspend fun setExplanationVoice(on: Boolean) {
        dataStore.edit { it[explanationVoiceKey] = on }
    }

    private fun isMinuteOfDay(value: Int) = value in 0 until 24 * 60
}
