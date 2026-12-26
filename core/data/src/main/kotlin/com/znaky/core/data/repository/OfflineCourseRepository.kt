package com.znaky.core.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.znaky.core.domain.repository.CourseRepository
import com.znaky.core.domain.repository.LessonProgress
import com.znaky.core.domain.repository.nextLesson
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
import kotlinx.coroutines.withContext
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/** Reads the reading progress that the theory screens keep in the «theory_read» and «reader» preferences. */
@Singleton
class OfflineCourseRepository @Inject constructor(@ApplicationContext private val context: Context) : CourseRepository {
    private val theory get() = context.getSharedPreferences("theory_read", Context.MODE_PRIVATE)
    private val reader get() = context.getSharedPreferences("reader", Context.MODE_PRIVATE)

    private fun readIds(): Set<String> = theory.getStringSet("read", emptySet()).orEmpty().toSet()

    private val boatLessons: Set<String> by lazy { lessonIds("boat") + lessonIds("psvv") }

    /** «boat-1» … : sections with text; appendices carry a label of their own («Д1») and are reference material. */
    private fun lessonIds(book: String): Set<String> = runCatching {
        val root = JSONObject(context.assets.open("pdr/$book.json").bufferedReader().use { it.readText() })
        val labels = root.optJSONObject("sectionLabels")
        val sections = root.getJSONArray("sections")
        (0 until sections.length()).map { sections.getJSONObject(it) }
            .filter { it.getJSONArray("points").length() > 0 && labels?.has("${it.getInt("n")}") != true }
            .map { "$book-${it.getInt("n")}" }
            .toSet()
    }.getOrDefault(emptySet())

    override fun observeBoatLessons(): Flow<LessonProgress> = callbackFlow {
        val prefs = theory
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(Unit) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(Unit)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate().map {
        val read = readIds()
        LessonProgress(done = boatLessons.count { it in read }, total = boatLessons.size)
    }.flowOn(Dispatchers.IO)

    override suspend fun resumeSection(vehicle: Vehicle): Int? = withContext(Dispatchers.IO) {
        if (!vehicle.roadRules) return@withContext null
        val key = vehicle.readingKey(PDR_BOOK)
        val read = readIds().filter { it.startsWith("$key-") }.mapNotNull { it.removePrefix("$key-").toIntOrNull() }.toSet()
        nextLesson(reader.getInt("last:$key", -1), read, PDR_SECTIONS)
    }

    private companion object {
        const val PDR_SECTIONS = 34
    }
}
