package com.znaky.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.znaky.core.data.repository.CourseMigration
import com.znaky.core.data.repository.DataStoreResumeStore
import com.znaky.core.data.AndroidExamClock
import com.znaky.core.data.backup.FileProgressBackup
import com.znaky.core.data.repository.EXAM_ATTEMPT_STORE
import com.znaky.core.data.repository.ExamAttemptMigration
import com.znaky.core.data.repository.DataStoreExamAttemptStore
import com.znaky.core.data.repository.DataStoreSettingsRepository
import com.znaky.core.data.repository.OfflineCourseRepository
import com.znaky.core.data.repository.OfflineProgressRepository
import com.znaky.core.data.repository.OfflineQuestionRepository
import com.znaky.core.domain.StartExamUseCase
import com.znaky.core.domain.backup.ProgressBackup
import com.znaky.core.domain.exam.ExamAttemptStore
import com.znaky.core.domain.exam.ExamAttempts
import com.znaky.core.domain.exam.ExamClock
import com.znaky.core.domain.plan.ObserveStudyDayUseCase
import com.znaky.core.domain.plan.PlanSessionUseCase
import com.znaky.core.domain.readiness.ReadinessCalculator
import com.znaky.core.domain.repository.CourseRepository
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.QuestionRepository
import com.znaky.core.domain.repository.SettingsRepository
import com.znaky.core.domain.resume.ObserveResumeUseCase
import com.znaky.core.domain.resume.ResumeStore
import com.znaky.core.domain.review.LeitnerScheduler
import com.znaky.core.domain.review.SimilarQuestionsUseCase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    produceMigrations = { listOf(CourseMigration(it)) },
)

private val Context.examAttemptDataStore: DataStore<Preferences> by preferencesDataStore(
    name = EXAM_ATTEMPT_STORE,
    produceMigrations = { listOf(ExamAttemptMigration(it.settingsDataStore)) },
)

@Module
@InstallIn(SingletonComponent::class)
internal abstract class RepositoryModule {
    @Binds
    abstract fun bindProgressBackup(impl: FileProgressBackup): ProgressBackup

    @Binds
    abstract fun bindQuestionRepository(impl: OfflineQuestionRepository): QuestionRepository

    @Binds
    abstract fun bindProgressRepository(impl: OfflineProgressRepository): ProgressRepository

    @Binds
    abstract fun bindCourseRepository(impl: OfflineCourseRepository): CourseRepository

    @Binds
    abstract fun bindExamAttemptStore(impl: DataStoreExamAttemptStore): ExamAttemptStore

    @Binds
    abstract fun bindExamClock(impl: AndroidExamClock): ExamClock

    @Binds
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindResumeStore(impl: DataStoreResumeStore): ResumeStore
}

/** Domain classes are plain Kotlin (no DI annotations), so they are provided here. */
@Module
@InstallIn(SingletonComponent::class)
internal object DomainModule {
    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> = context.settingsDataStore

    @Provides
    @Singleton
    @Named(EXAM_ATTEMPT_STORE)
    fun provideExamAttemptDataStore(@ApplicationContext context: Context): DataStore<Preferences> = context.examAttemptDataStore

    @Provides
    fun provideLeitnerScheduler() = LeitnerScheduler()

    @Provides
    fun provideReadinessCalculator() = ReadinessCalculator()

    @Provides
    fun provideStartExamUseCase(questions: QuestionRepository, settings: SettingsRepository, clock: ExamClock) =
        StartExamUseCase(questions, settings, clock)

    @Provides
    fun provideStudyDay(progress: ProgressRepository, questions: QuestionRepository, settings: SettingsRepository) =
        ObserveStudyDayUseCase(progress, questions, settings)

    @Provides
    fun providePlanSession(day: ObserveStudyDayUseCase, progress: ProgressRepository, questions: QuestionRepository, settings: SettingsRepository) =
        PlanSessionUseCase(day, progress, questions, settings)

    @Provides
    fun provideExamAttempts(questions: QuestionRepository, store: ExamAttemptStore, clock: ExamClock) =
        ExamAttempts(questions, store, clock)

    @Provides
    fun provideSimilarQuestions(questions: QuestionRepository, settings: SettingsRepository) = SimilarQuestionsUseCase(questions, settings)

    @Provides
    fun provideResume(settings: SettingsRepository, store: ResumeStore, courses: CourseRepository, progress: ProgressRepository, questions: QuestionRepository) =
        ObserveResumeUseCase(settings, store, courses, progress, questions)
}
