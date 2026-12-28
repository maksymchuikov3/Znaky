package com.znaky.core.domain.reminder

import com.znaky.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/** Schedules the daily study reminders. Implemented by the app with the system alarm service. */
interface ReminderScheduler {
    /** Reminds every day at [minuteOfDay] local time; null cancels the reminder. */
    fun schedule(minuteOfDay: Int?)

    /** A second daily reminder to go over mistakes; null cancels it. */
    fun scheduleEvening(minuteOfDay: Int?)
}

/** What the usual daily reminder says; the first launch shows the same words. */
data class ReminderText(val title: String, val text: String)

fun studyReminder(water: Boolean) = ReminderText(
    "Зелене світло для 10 хвилин 🚦",
    if (water) "Час для наступного уроку курсу судноводія." else "Кілька питань чекають на повтор. Поїхали?",
)

/** Sets both reminders the way they are saved in [settings]. */
suspend fun ReminderScheduler.scheduleSaved(settings: SettingsRepository) {
    scheduleSavedDaily(settings)
    scheduleSavedEvening(settings)
}

suspend fun ReminderScheduler.scheduleSavedDaily(settings: SettingsRepository) = schedule(settings.reminderAt.first())

suspend fun ReminderScheduler.scheduleSavedEvening(settings: SettingsRepository) =
    scheduleEvening(if (settings.eveningReview.first()) settings.eveningAt.first() else null)
