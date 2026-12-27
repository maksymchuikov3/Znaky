package com.znaky.core.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.znaky.core.domain.repository.BoatCourse
import com.znaky.core.domain.repository.BoatLesson
import com.znaky.core.domain.repository.CourseRepository
import com.znaky.core.domain.repository.Lesson
import com.znaky.core.model.PDR_BOOK
import com.znaky.core.model.Vehicle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Reads the reading progress that the theory screens keep in the «theory_read» preferences. */
@Singleton
class OfflineCourseRepository @Inject constructor(@ApplicationContext private val context: Context) : CourseRepository {
    private val theory get() = context.getSharedPreferences("theory_read", Context.MODE_PRIVATE)
    private fun readIds(): Set<String> = theory.getStringSet("read", emptySet()).orEmpty().toSet()

    private val books = ConcurrentHashMap<String, List<Lesson>>()

    /** Sections with text; appendices carry a label of their own («Д1») and are reference material. */
    private fun sectionsOf(book: String): List<Lesson> = books.getOrPut(book) {
        runCatching {
            val root = JSONObject(context.assets.open("pdr/$book.json").bufferedReader().use { it.readText() })
            val labels = root.optJSONObject("sectionLabels")
            val sections = root.getJSONArray("sections")
            (0 until sections.length()).map { sections.getJSONObject(it) }
                .filter { it.getJSONArray("points").length() > 0 }
                .map {
                    Lesson(
                        book, it.getInt("n"), it.getString("title"),
                        appendix = labels?.has("${it.getInt("n")}") == true, points = it.getJSONArray("points").length(),
                    )
                }
        }.getOrDefault(emptyList())
    }

    private fun observeChanges(prefs: SharedPreferences): Flow<Unit> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(Unit) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(Unit)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate()

    private fun observeRead(): Flow<Set<String>> = observeChanges(theory).map { readIds() }

    override fun observeLessons(vehicle: Vehicle): Flow<List<Lesson>> = observeRead().map { read ->
        // Small-vessel rules first, then the rules of navigation.
        val course = if (vehicle.roadRules) listOf(PDR_BOOK) else listOf("boat", "psvv")
        course.flatMap(::sectionsOf).map { it.copy(read = "${vehicle.readingKey(it.book)}-${it.section}" in read) }
    }.flowOn(Dispatchers.IO)

    /** Finished lessons and the last card of the skipper course; feature:car keeps the moto course in the same file. */
    private val course get() = context.getSharedPreferences("course_progress", Context.MODE_PRIVATE)

    private val boatLessons: List<BoatLesson> by lazy {
        runCatching {
            val root = JSONObject(context.assets.open("courses/boat.json").bufferedReader().use { it.readText() })
            val lessons = root.getJSONArray("lessons")
            (0 until lessons.length()).map { lessons.getJSONObject(it) }
                .map { BoatLesson(it.getString("id"), it.getString("title"), it.getJSONArray("cards").length()) }
        }.getOrDefault(emptyList())
    }

    override fun observeBoatCourse(): Flow<BoatCourse> = observeChanges(course).map {
        val done = course.getStringSet(BOAT_DONE, emptySet()).orEmpty()
        BoatCourse(
            lessons = boatLessons.map { it.copy(done = it.id in done) },
            lastLesson = course.getString(BOAT_LESSON, null),
            lastCard = course.getInt(BOAT_CARD, 0),
        )
    }.flowOn(Dispatchers.IO)

    override fun saveBoatCard(lesson: String, card: Int) {
        if (lesson in course.getStringSet(BOAT_DONE, emptySet()).orEmpty()) return
        course.edit().putString(BOAT_LESSON, lesson).putInt(BOAT_CARD, card).apply()
    }

    override fun finishBoatLesson(lesson: String) {
        val done = course.getStringSet(BOAT_DONE, emptySet()).orEmpty() + lesson
        course.edit().putStringSet(BOAT_DONE, done).apply {
            if (course.getString(BOAT_LESSON, null) == lesson) remove(BOAT_LESSON).remove(BOAT_CARD)
        }.apply()
    }

    private companion object {
        // «boat» holds the retold lessons of versions up to 0.1.55; the lessons of clauses start from zero.
        const val BOAT_DONE = "boat-rules"
        const val BOAT_LESSON = "boat-rules:lesson"
        const val BOAT_CARD = "boat-rules:card"
    }
}
