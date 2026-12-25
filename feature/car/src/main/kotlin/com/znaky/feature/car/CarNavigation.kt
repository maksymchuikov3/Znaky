package com.znaky.feature.car

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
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
@Serializable data class CourseLessonRoute(val courseId: String, val chapterId: String)

/** «Огляд ТЗ»: [vehicle] is car, ev, moto or boat. */
@Serializable data class OverviewRoute(val vehicle: String = "car")
@Serializable data class OverviewSystemRoute(val id: String)

fun NavGraphBuilder.carScreens(
    navController: NavController,
    onTrainTopic: (topicId: String) -> Unit,
    /** Opens the full rules for a course: ПДР for «moto», the small-vessel rules for «boat». */
    onOpenRules: (courseId: String) -> Unit,
    /** Opens a cited clause of the Rules in the theory. */
    onOpenTheory: (section: Int, point: String?) -> Unit,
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
            )
        }
    }
    composable<OverviewSystemRoute> { entry ->
        SectionTheme { OverviewLessonScreen(entry.toRoute<OverviewSystemRoute>().id, onBack = back, onOpenAnatomy = { navController.navigate(AnatomyRoute(it)) }) }
    }
    composable<CourseRoute> { entry ->
        val id = entry.toRoute<CourseRoute>().id
        SectionTheme {
            CourseScreen(
                courseId = id,
                onBack = back,
                onOpenChapter = { navController.navigate(CourseLessonRoute(id, it)) },
                onOpenAnatomy = { navController.navigate(AnatomyRoute(it)) },
                onTrain = onTrainTopic,
                onOpenRules = { onOpenRules(id) },
            )
        }
    }
    composable<CourseLessonRoute> { entry ->
        val route = entry.toRoute<CourseLessonRoute>()
        SectionTheme {
            CourseLessonScreen(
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
                onOpenTheory = { onOpenTheory(it.section, it.point) },
            )
        }
    }
}
