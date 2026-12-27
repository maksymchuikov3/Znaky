package com.znaky.core.data.repository

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.PDR_BOOK
import com.znaky.core.model.Vehicle

internal val CATEGORY_KEY = stringPreferencesKey("license_category")

/** The course studied when progress became separate for each course: progress saved earlier belongs to it. */
internal val LEGACY_COURSE_KEY = stringPreferencesKey("legacy_course")

internal val Preferences.category: LicenseCategory
    get() = this[CATEGORY_KEY]?.let { runCatching { LicenseCategory.valueOf(it) }.getOrNull() } ?: LicenseCategory.B

internal fun examDateKey(v: Vehicle) = longPreferencesKey("exam_date_${v.key}")

/** The learner chose or confirmed the exam date of [v]; absent for dates saved by 0.1.54 and earlier. */
internal fun examDateCheckedKey(v: Vehicle) = booleanPreferencesKey("exam_date_checked_${v.key}")
internal fun planDaysKey(v: Vehicle) = intPreferencesKey("plan_days_${v.key}")
internal fun planWeekdaysKey(v: Vehicle) = intPreferencesKey("plan_weekdays_${v.key}")
internal fun planExtraDaysKey(v: Vehicle) = stringSetPreferencesKey("plan_extra_days_${v.key}")
internal fun planKeptKey(v: Vehicle) = longPreferencesKey("plan_kept_${v.key}")
internal fun planMinutesKey(v: Vehicle) = intPreferencesKey("plan_minutes_${v.key}")

private val OldExamDate = longPreferencesKey("exam_date")
private val OldPlanDays = intPreferencesKey("plan_days")
private val OldPlanMinutes = intPreferencesKey("plan_minutes")

/**
 * Runs once, before the settings are first read: the exam date, the study plan and the sections read so far were
 * shared by all vehicles; they go to the course chosen at that moment, and the others start empty. Skippers have
 * no exam here, so what they had saved in the road course goes to the car.
 */
internal class CourseMigration(private val context: Context) : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences) = currentData[LEGACY_COURSE_KEY] == null

    override suspend fun migrate(currentData: Preferences): Preferences {
        val active = currentData.category.vehicle
        val course = if (active == Vehicle.BOAT) Vehicle.CAR else active
        moveStarted(active)
        if (course == Vehicle.MOTO) moveReading(course)
        return currentData.toMutablePreferences().apply {
            this[OldExamDate]?.let { this[examDateKey(course)] = it }
            this[OldPlanDays]?.let { this[planDaysKey(course)] = it }
            this[OldPlanMinutes]?.let { this[planMinutesKey(course)] = it }
            remove(OldExamDate)
            remove(OldPlanDays)
            remove(OldPlanMinutes)
            this[LEGACY_COURSE_KEY] = course.key
        }.toPreferences()
    }

    override suspend fun cleanUp() = Unit

    private fun moveStarted(active: Vehicle) {
        val home = context.getSharedPreferences("home", Context.MODE_PRIVATE)
        if (home.getBoolean("started", false)) home.edit().putBoolean("started_${active.key}", true).remove("started").commit()
    }

    /** Sections read, last pages and the last section of the ПДР. */
    private fun moveReading(course: Vehicle) {
        val key = course.readingKey(PDR_BOOK)
        val theory = context.getSharedPreferences("theory_read", Context.MODE_PRIVATE)
        val read = theory.getStringSet("read", emptySet()).orEmpty()
        theory.edit().putStringSet("read", read.map { if (it.startsWith("$PDR_BOOK-")) key + it.removePrefix(PDR_BOOK) else it }.toSet()).commit()
        val reader = context.getSharedPreferences("reader", Context.MODE_PRIVATE)
        reader.edit().apply {
            reader.all.forEach { (name, value) ->
                val moved = when {
                    name.startsWith("page:$PDR_BOOK-") -> "page:$key" + name.removePrefix("page:$PDR_BOOK")
                    name == "last:$PDR_BOOK" -> "last:$key"
                    else -> null
                }
                if (moved != null && value is Int) { putInt(moved, value); remove(name) }
            }
        }.commit()
    }
}
