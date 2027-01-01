package com.znaky.core.domain.repository

import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.Vehicle
import kotlinx.coroutines.flow.Flow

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

    /** The vehicle was chosen on the first launch. */
    val onboardingDone: Flow<Boolean>

    suspend fun setOnboardingDone(done: Boolean)

    /** Minute of the day the daily reminder comes at (0..1439), or null when reminders are off. */
    val reminderAt: Flow<Int?>

    suspend fun setReminderAt(minuteOfDay: Int?)

    /** The time chosen last, also while reminders are off: switching them on again brings it back. */
    val lastReminderAt: Flow<Int>

    val themeMode: Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)

    /** Exam day of the chosen course at the ТСЦ as a local epoch day, or null when not chosen yet. */
    val examDate: Flow<Long?>

    /** Saves a date the learner chose; it needs no check after that. */
    suspend fun setExamDate(epochDay: Long?)

    /**
     * The date of the chosen course was saved by 0.1.54 or earlier. The first launch used to put a date in
     * 30 days there when its steps were skipped, so the learner has to confirm it once.
     */
    val examDateUnchecked: Flow<Boolean>

    /** Keeps the saved date and does not ask about it again. */
    suspend fun confirmExamDate()

    /** The study plan is to be offered once, after the first finished lesson. */
    val planOffer: Flow<Boolean>

    suspend fun setPlanOffer(pending: Boolean)

    /** Reminders are to be offered once, after a finished lesson. */
    val reminderOffer: Flow<Boolean>

    suspend fun setReminderOffer(pending: Boolean)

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

    /** Minute of the day the evening reminder comes at. */
    val eveningAt: Flow<Int>

    suspend fun setEveningAt(minuteOfDay: Int)

    /** Explanations are read aloud when they open; off until switched on. */
    val explanationVoice: Flow<Boolean>

    suspend fun setExplanationVoice(on: Boolean)
}

/** 19:00, until another time is chosen. */
const val DEFAULT_REMINDER_AT = 19 * 60

/** 20:00, until another time is chosen. */
const val DEFAULT_EVENING_AT = 20 * 60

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
