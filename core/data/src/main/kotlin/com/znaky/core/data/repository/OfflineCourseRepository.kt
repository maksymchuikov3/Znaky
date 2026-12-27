package com.znaky.core.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.znaky.core.domain.repository.CourseRepository
import com.znaky.core.domain.repository.Lesson
import com.znaky.core.domain.repository.LessonProgress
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

    private fun observeRead(): Flow<Set<String>> = callbackFlow {
        val prefs = theory
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(Unit) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(Unit)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate().map { readIds() }

    override fun observeLessons(vehicle: Vehicle): Flow<List<Lesson>> = observeRead().map { read ->
        // Small-vessel rules first, then the rules of navigation.
        val course = if (vehicle.roadRules) listOf(PDR_BOOK) else listOf("boat", "psvv")
        course.flatMap(::sectionsOf).map { it.copy(read = "${vehicle.readingKey(it.book)}-${it.section}" in read) }
    }.flowOn(Dispatchers.IO)

    override fun observeBoatLessons(): Flow<LessonProgress> = observeLessons(Vehicle.BOAT).map { all ->
        val lessons = all.filter { !it.appendix }
        LessonProgress(done = lessons.count { it.read }, total = lessons.size)
    }
}
