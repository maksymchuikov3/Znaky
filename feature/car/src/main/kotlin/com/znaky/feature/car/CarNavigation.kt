package com.znaky.feature.car

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.znaky.core.designsystem.component.RuleTarget
import kotlinx.serialization.Serializable

@Serializable data object GlossaryRoute

/** Glossary games; [chapter] is a TermCategory name, or null for the whole glossary. */
@Serializable data class GlossaryQuizRoute(val chapter: String? = null)
@Serializable data class GlossaryCardsRoute(val chapter: String? = null)

/** The 3D model on the whole screen: [kind] is ice, ev, moto or boat. */
@Serializable data class AnatomyRoute(val kind: String = "ice")

/** A theory course outside the car programme: «moto» (A, A1) or «boat» (судноводій). */
@Serializable data class CourseRoute(val id: String)
@Serializable data class CourseLessonRoute(val courseId: String, val chapterId: String, val card: Int = 0)

/** Its lessons are clauses of the rules, unlike the other courses. */
private const val BOAT_COURSE = "boat"

/** «Будова»: [vehicle] is car, ev, moto or boat. */
@Serializable data class OverviewRoute(val vehicle: String = "car")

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
            OverviewScreen(
                entry.toRoute<OverviewRoute>().vehicle, onBack = back,
                onOpen3D = { navController.navigate(AnatomyRoute(it)) },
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
            LaunchedEffect(route.topic) { progress.open(topicKey(route.topic)) }
            if (book != null && block != null && route.topic in block.topics) TopicScreen(
                book, block, route.topic, rememberLessons(), onBack = back,
                onNext = { next ->
                    progress.markDone(topicKey(route.topic))
                    if (next != null) go(next) else back()
                },
                onPrevious = { go(it) },
                onTest = { onPractice(it.topic, it.title, it.count, it.filter) },
                onOpenTheory = onOpenTheory,
            )
        }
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
        val kind = entry.toRoute<AnatomyRoute>().kind
        val book = rememberBlocks()
        val data = rememberAnatomyData()
        SectionTheme {
            if (book != null && data != null) VehicleExplorer(kind, data, onClose = back) { part ->
                book.topicOf(kind, part)?.let { (block, topic) -> navController.navigate(PartTopicRoute(block.id, topic)) }
            }
        }
    }
}
