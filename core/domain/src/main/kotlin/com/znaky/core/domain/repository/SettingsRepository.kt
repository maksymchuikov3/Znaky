package com.znaky.core.domain.repository

import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.Vehicle
import kotlinx.coroutines.flow.Flow

/** When the user plans to take the exam, chosen during onboarding. */
enum class ExamHorizon(val label: String, val days: Int?) {
    TWO_WEEKS("За 2 тижні", 14),
    MONTH("За місяць", 30),
    TWO_MONTHS("За 2 місяці", 60),
    UNKNOWN("Ще не знаю", null),
}

/** App colours: light by default, or dark, or following the phone. */
enum class ThemeMode(val label: String) {
    LIGHT("Світла"),
    DARK("Темна"),
    SYSTEM("Як у телефоні"),
}

interface SettingsRepository {
    val licenseCategory: Flow<LicenseCategory>

    suspend fun setLicenseCategory(category: LicenseCategory)

    /** The course that owns the progress saved before every course got its own. */
    val legacyCourse: Flow<Vehicle>

    /** Whether the three onboarding steps were completed (or skipped). */
    val onboardingDone: Flow<Boolean>

    suspend fun setOnboardingDone(done: Boolean)

    val examHorizon: Flow<ExamHorizon>

    suspend fun setExamHorizon(horizon: ExamHorizon)

    /** Hour of the daily reminder (0..23), or null when reminders are off. */
    val reminderHour: Flow<Int?>

    suspend fun setReminderHour(hour: Int?)

    val themeMode: Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)

    /** Exam day of the chosen course at the ТСЦ as a local epoch day, or null when not chosen yet. */
    val examDate: Flow<Long?>

    suspend fun setExamDate(epochDay: Long?)

    /** Study plan of the chosen course: the days of the week and minutes a day the learner wants to study. */
    val studyPlan: Flow<StudyPlan>

    suspend fun setStudyPlan(plan: StudyPlan)

    /** Days of the week the daily reminder fires, bit 0 = Monday … bit 6 = Sunday. */
    val reminderDays: Flow<Int>

    suspend fun setReminderDays(mask: Int)

    /** The reminder three days before the exam says so. */
    val examAlert: Flow<Boolean>

    suspend fun setExamAlert(on: Boolean)

    /** A second, evening reminder to go over mistakes. */
    val eveningReview: Flow<Boolean>

    suspend fun setEveningReview(on: Boolean)
}

/** Monday to Friday. */
const val WEEKDAYS_MASK = 0b0011111

/** Every day of the week. */
const val ALL_DAYS_MASK = 0b1111111

/** When the learner studies. */
data class StudyPlan(
    /** Bit d (0 = Monday) set = a study day; at least one. */
    val weekdays: Int = firstWeekdays(6),
    /** 5..120 */
    val minutesPerDay: Int = 25,
    /** Single days (local epoch days) added to catch up. */
    val extraDays: Set<Long> = emptySet(),
    /** The missed day after which the learner chose to keep the schedule: it is not offered again for that day. */
    val keptAfterMissed: Long? = null,
) {
    val daysPerWeek: Int get() = Integer.bitCount(weekdays and ALL_DAYS_MASK)

    /** [weekday] 0 = Monday … 6 = Sunday. */
    fun studiesOn(weekday: Int): Boolean = weekdays and (1 shl weekday) != 0
}

/** The first [count] days of the week, from Monday. */
fun firstWeekdays(count: Int): Int = (1 shl count.coerceIn(1, 7)) - 1
