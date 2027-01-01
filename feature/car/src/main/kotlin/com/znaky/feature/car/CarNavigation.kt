package com.znaky.feature.car

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.znaky.core.designsystem.component.RuleTarget
import kotlinx.serialization.Serializable

@Serializable data class CarTopicRoute(val id: String, val step: Int = 0)
@Serializable data object GlossaryRoute

/** Glossary games; [chapter] is a TermCategory name, or null for the whole glossary. */
@Serializable data class GlossaryQuizRoute(val chapter: String? = null)
@Serializable data class GlossaryCardsRoute(val chapter: String? = null)

/** «Будова авто»: [kind] is ice, ev, moto or boat. */
@Serializable data class AnatomyRoute(val kind: String = "ice", val fullscreen: Boolean = false)

/** A theory course outside the car programme: «moto» (A, A1) or «boat» (судноводій). */
@Serializable data class CourseRoute(val id: String)
@Serializable data class CourseLessonRoute(val courseId: String, val chapterId: String, val card: Int = 0)

/** Its lessons are clauses of the rules, unlike the other courses. */
private const val BOAT_COURSE = "boat"

/** «Огляд ТЗ»: [vehicle] is car, ev, moto or boat. */
@Serializable data class OverviewRoute(val vehicle: String = "car")
@Serializable data class OverviewSystemRoute(val id: String)

/** One block of «Будова», and one part of it. */
@Serializable data class PartBlockRoute(val id: String)
@Serializable data class PartTopicRoute(val block: String, val topic: String)

fun NavGraphBuilder.carScreens(
    navController: NavController,
    onTrainTopic: (topicId: String) -> Unit,
    /** Opens the full ПДР from the moto course. */
    onOpenRules: () -> Unit,
    /** Opens a cited clause of the Rules in the theory. */
    onOpenTheory: (RuleTarget) -> Unit,
    /** Starts the questions of an exam topic whose text contains [filter]. */
    onPractice: (topicId: String, title: String, count: Int, filter: String?) -> Unit,
) {
    val back: () -> Unit = { navController.popBackStack() }
    composable<CarTopicRoute> { entry ->
        val route = entry.toRoute<CarTopicRoute>()
        SectionTheme { CarTopicScreen(route.id, route.step, onBack = back, onTrain = onTrainTopic) }
    }
    composable<GlossaryRoute> {
        GlossaryScreen(
            onBack = back,
            onQuiz = { navController.navigate(GlossaryQuizRoute(it)) },
            onCards = { navController.navigate(GlossaryCardsRoute(it)) },
        )
    }
    composable<GlossaryQuizRoute> { entry -> GlossaryQuizScreen(entry.toRoute<GlossaryQuizRoute>().chapter, onBack = back) }
    composable<GlossaryCardsRoute> { entry -> GlossaryCardsScreen(entry.toRoute<GlossaryCardsRoute>().chapter, onBack = back) }
    composable<OverviewRoute> { entry ->
        SectionTheme {
            OverviewScreen(entry.toRoute<OverviewRoute>().vehicle, onBack = back, onOpenSystem = { navController.navigate(OverviewSystemRoute(it)) }, onOpen3D = { navController.navigate(AnatomyRoute(it)) },
                onFullscreen = { navController.navigate(AnatomyRoute(it, fullscreen = true)) },
                onBlock = { navController.navigate(PartBlockRoute(it)) },
                onTopic = { block, topic -> navController.navigate(PartTopicRoute(block, topic)) },
            )
        }
    }
    composable<PartBlockRoute> { entry ->
        val done by hiltViewModel<OverviewViewModel>().done.collectAsStateWithLifecycle()
        SectionTheme {
            val book = rememberBlocks()
            val block = book?.blocks?.get(entry.toRoute<PartBlockRoute>().id)
            if (book != null && block != null) BlockScreen(
                book, block, done, onBack = back,
                onTopic = { navController.navigate(PartTopicRoute(block.id, it)) },
                onTest = { onPractice(it.topic, it.title, it.count, it.filter) },
            )
        }
    }
    composable<PartTopicRoute> { entry ->
        val route = entry.toRoute<PartTopicRoute>()
        val progress = hiltViewModel<OverviewViewModel>()
        // Another topic takes the place of this one, so «Назад» leads to the block.
        fun go(topic: String) = navController.navigate(PartTopicRoute(route.block, topic)) { popUpTo<PartTopicRoute> { inclusive = true } }
        SectionTheme {
            val book = rememberBlocks()
            val block = book?.blocks?.get(route.block)
            if (book != null && block != null && route.topic in block.topics) TopicScreen(
                book, block, route.topic, onBack = back,
                onNext = { next ->
                    progress.markDone(topicKey(route.topic))
                    if (next != null) go(next) else back()
                },
                onPrevious = { go(it) },
                onLesson = { navController.navigate(OverviewSystemRoute(it)) },
                onOpenTheory = onOpenTheory,
            )
        }
    }
    composable<OverviewSystemRoute> { entry ->
        SectionTheme { OverviewLessonScreen(entry.toRoute<OverviewSystemRoute>().id, onBack = back, onOpenAnatomy = { navController.navigate(AnatomyRoute(it)) }) }
    }
    composable<CourseRoute> { entry ->
        val id = entry.toRoute<CourseRoute>().id
        SectionTheme {
            if (id == BOAT_COURSE) BoatCourseScreen(onBack = back, onOpenLesson = { lesson, card -> navController.navigate(CourseLessonRoute(id, lesson, card)) })
            else CourseScreen(
                courseId = id,
                onBack = back,
                onOpenChapter = { navController.navigate(CourseLessonRoute(id, it)) },
                onOpenAnatomy = { navController.navigate(AnatomyRoute(it)) },
                onTrain = onTrainTopic,
                onOpenRules = onOpenRules,
            )
        }
    }
    composable<CourseLessonRoute> { entry ->
        val route = entry.toRoute<CourseLessonRoute>()
        SectionTheme {
            if (route.courseId == BOAT_COURSE) BoatLessonScreen(route.chapterId, route.card, onBack = back, onOpenTheory = onOpenTheory)
            else CourseLessonScreen(
                courseId = route.courseId,
                chapterId = route.chapterId,
                onBack = back,
                onTrain = onTrainTopic,
                onOpenAnatomy = { navController.navigate(AnatomyRoute(it)) },
            )
        }
    }
    composable<AnatomyRoute> { entry ->
        val route = entry.toRoute<AnatomyRoute>()
        val progress = hiltViewModel<OverviewViewModel>()
        val done by progress.done.collectAsStateWithLifecycle()
        val last by progress.last.collectAsStateWithLifecycle()
        val lessons = remember(progress) { lessonsByKind(progress.book) }
        SectionTheme {
            AnatomyScreen(
                route.kind, startFullscreen = route.fullscreen, shelf = remember(lessons, done, last) { LessonShelf(lessons, done, last) }, onBack = back,
                onOpenLesson = { lesson -> navController.navigate(lesson.topic?.let { CarTopicRoute(it) } ?: OverviewSystemRoute(lesson.id)) },
                onOpenCourse = { navController.navigate(CourseRoute(it)) },
                onOpenGlossary = { navController.navigate(GlossaryRoute) },
                onOpenTheory = onOpenTheory,
            )
        }
    }
}
