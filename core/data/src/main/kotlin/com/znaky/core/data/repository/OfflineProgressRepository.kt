package com.znaky.core.data.repository

import com.znaky.core.database.dao.ProgressDao
import com.znaky.core.database.entity.AnswerLogEntity
import com.znaky.core.database.entity.BookmarkEntity
import com.znaky.core.database.entity.ReviewCardEntity
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.repository.StudiedToday
import com.znaky.core.domain.review.LeitnerScheduler
import com.znaky.core.model.AnswerRecord
import com.znaky.core.model.ExamResult
import com.znaky.core.model.LicenseCategory
import com.znaky.core.model.ReviewCard
import com.znaky.core.model.TopicProgress
import com.znaky.core.model.topicIsFor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class OfflineProgressRepository @Inject constructor(
    private val dao: ProgressDao,
    private val scheduler: LeitnerScheduler,
    private val settings: SettingsRepository,
) : ProgressRepository {
    private val adoptMutex = Mutex()
    private var adopted = false

    /** Progress saved before every course had its own goes to the course that was studied then. */
    private suspend fun adoptLegacy() = adoptMutex.withLock {
        if (!adopted) {
            dao.adoptLegacy(settings.legacyCourse.first().key)
            adopted = true
        }
    }

    private val category: Flow<LicenseCategory> = flow {
        adoptLegacy()
        emitAll(settings.licenseCategory)
    }

    private val course: Flow<String> = category.map { it.vehicle.key }.distinctUntilChanged()

    private fun <T> ofCourse(query: (String) -> Flow<T>): Flow<T> = course.flatMapLatest { query(it) }

    /**
     * The same, with a check whether a topic belongs to the chosen category: progress from before the courses were
     * separate may hold questions of another one.
     */
    private fun <T> ofCategory(query: (course: String, isFor: (topicId: String) -> Boolean) -> Flow<T>): Flow<T> =
        category.flatMapLatest { category -> query(category.vehicle.key) { topicIsFor(it, category) } }

    private fun today(): Long = LocalDate.now().toEpochDay()

    override suspend fun recordAnswer(record: AnswerRecord): ReviewCard {
        val course = course.first()
        dao.insertAnswer(
            AnswerLogEntity(
                questionId = record.questionId,
                answerId = record.answerId,
                isCorrect = record.isCorrect,
                answeredAtMillis = record.answeredAtMillis,
                course = course,
            ),
        )
        val next = scheduler.schedule(getReviewCard(record.questionId), record.questionId, record.isCorrect, today(), settings.examDate.first())
        return save(next, course)
    }

    override suspend fun getReviewCard(questionId: String): ReviewCard? =
        dao.getReviewCard(course.first(), questionId)?.let { ReviewCard(it.questionId, it.box, it.dueEpochDay) }

    override suspend fun setDoubtful(questionId: String, before: ReviewCard?, doubtful: Boolean): ReviewCard =
        save(scheduler.schedule(before, questionId, wasCorrect = true, today(), settings.examDate.first(), doubtful), course.first())

    private suspend fun save(card: ReviewCard, course: String): ReviewCard {
        dao.upsertReviewCard(ReviewCardEntity(card.questionId, card.box, card.dueEpochDay, course))
        return card
    }

    override fun observeReviewCards(): Flow<List<ReviewCard>> =
        ofCategory { course, isFor -> dao.observeReviewCards(course).map { rows -> rows.filter { isFor(it.topicId) }.map { ReviewCard(it.questionId, it.box, it.dueEpochDay) } } }

    override fun observeMistakes(): Flow<Map<String, Long>> =
        ofCategory { course, isFor -> dao.observeMistakes(course).map { rows -> rows.filter { isFor(it.topicId) }.associate { it.questionId to it.answeredAtMillis } } }

    override fun observeLastMistakes(): Flow<Map<String, Long>> =
        ofCategory { course, isFor -> dao.observeLastMistakes(course).map { rows -> rows.filter { isFor(it.topicId) }.associate { it.questionId to it.answeredAtMillis } } }

    override fun observeBookmarks(): Flow<List<String>> = dao.observeBookmarks()

    override suspend fun setBookmarked(questionId: String, bookmarked: Boolean) {
        if (bookmarked) dao.insertBookmark(BookmarkEntity(questionId, System.currentTimeMillis()))
        else dao.deleteBookmark(questionId)
    }

    override suspend fun saveExamResult(result: ExamResult) = dao.insertExamResult(result.toEntity(course.first()))

    override fun observeExamResults(): Flow<List<ExamResult>> =
        ofCourse(dao::observeExamResults).map { rows -> rows.map { it.toModel() } }

    /** Only the topics of the chosen category, so shares of the whole never exceed 100%. */
    override fun observeTopicProgress(): Flow<List<TopicProgress>> =
        ofCategory { course, isFor -> dao.observeTopicProgress(course).map { rows -> rows.filter { isFor(it.topicId) }.map { it.toModel() } } }

    override fun observeDueForReview(): Flow<List<String>> = 
        ofCategory { course, isFor -> dao.observeDue(course, today()).map { rows -> rows.filter { isFor(it.topicId) }.map { it.questionId } } }

    override fun observeActiveDays(sinceEpochDay: Long): Flow<Set<Long>> {
        val offset = TimeZone.getDefault().rawOffset.toLong()
        val since = sinceEpochDay * 86_400_000L - offset
        return ofCourse { dao.observeActiveDays(it, since, offset) }.map { it.toSet() }
    }

    override fun observeStudiedToday(epochDay: Long): Flow<StudiedToday> {
        val since = midnight(epochDay)
        return ofCategory { course, isFor ->
            dao.observeStudiedSince(course, since).map { rows ->
                val (new, repeated) = rows.filter { isFor(it.topicId) }.partition { it.firstAnsweredAtMillis >= since }
                StudiedToday(new.mapTo(HashSet()) { it.questionId }, repeated.mapTo(HashSet()) { it.questionId })
            }
        }
    }

    override fun observeAnswerTimesBefore(epochDay: Long): Flow<List<Long>> =
        ofCourse { dao.observeAnswerTimes(it, midnight(epochDay), PACE_ANSWERS) }

    private fun midnight(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private companion object {
        /** Answers enough to tell the usual pace. */
        const val PACE_ANSWERS = 300
    }
}
