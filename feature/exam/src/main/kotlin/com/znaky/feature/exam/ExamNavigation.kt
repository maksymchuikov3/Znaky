package com.znaky.feature.exam

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.znaky.core.designsystem.component.RuleTarget
import kotlinx.serialization.Serializable

/** «Іспит» tab: the start of an exam, the study plan and the exams taken before. */
@Serializable
data object ExamIntroRoute

/** A running exam attempt; shows the result screen when finished. */
@Serializable
data object ExamRoute

/**
 * «Схоже питання»: another official question on the clause [ref]. [fromExam]: opened from the review of an
 * exam, whose result it does not change.
 */
@Serializable
data class SimilarRoute(val questionId: String, val ref: String, val fromExam: Boolean = false)

fun NavController.navigateToSimilar(questionId: String, ref: String, fromExam: Boolean = false) =
    navigate(SimilarRoute(questionId, ref, fromExam)) { launchSingleTop = true }

/** Similar questions answered from the review, as «id=true»; kept by the exam's place in the back stack. */
private const val SIMILAR_ANSWERS = "similarAnswers"

fun NavController.navigateToExam(navOptions: NavOptions? = null) = navigate(ExamRoute, navOptions)

/**
 * [onOpenTheory] opens the Rules from the mistakes review: a point ("9.4") in the reader, or the
 * whole section when its point is null.
 * [onNoExam] returns to the course when it has no questions for an exam.
 */
fun NavGraphBuilder.examScreens(
    navController: NavController,
    onStart: () -> Unit,
    onExit: () -> Unit,
    onRetry: () -> Unit,
    onOpenTheory: (RuleTarget) -> Unit,
    onNoExam: () -> Unit,
    /** Opens «Будова» of a car («ice») or a motorcycle («moto»). */
    onOpenVehicle: (kind: String) -> Unit,
    /** From the «Іспит» tab: the study plan, the settings, the sources, and home when the course has no exam. */
    onOpenPlan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSources: () -> Unit,
    onHome: () -> Unit,
) {
    composable<ExamIntroRoute> { ExamHomeScreen(onStart = onStart, onOpenPlan = onOpenPlan, onOpenSettings = onOpenSettings, onOpenSources = onOpenSources, onNoExam = onHome) }
    composable<ExamRoute> { entry ->
        val answered by entry.savedStateHandle.getStateFlow(SIMILAR_ANSWERS, arrayListOf<String>()).collectAsStateWithLifecycle()
        ExamScreen(
            onExit = onExit, onRetry = onRetry, onOpenTheory = onOpenTheory, onNoExam = onNoExam,
            onSimilar = { navController.navigateToSimilar(it.questionId, it.ref, fromExam = true) },
            onOpenVehicle = onOpenVehicle,
            similarResults = answered.associate { it.substringBefore('=') to it.endsWith("=true") },
        )
    }
    composable<SimilarRoute> { entry ->
        val route = entry.toRoute<SimilarRoute>()
        SimilarScreen(
            ref = route.ref,
            fromExam = route.fromExam,
            onBack = { navController.popBackStack() },
            onAnswered = { correct ->
                if (route.fromExam) navController.previousBackStackEntry?.savedStateHandle?.let { state ->
                    val before = state.get<ArrayList<String>>(SIMILAR_ANSWERS).orEmpty()
                    // The first try counts.
                    if (before.none { it.startsWith("${route.questionId}=") }) state[SIMILAR_ANSWERS] = ArrayList(before + "${route.questionId}=$correct")
                }
            },
            onOpenTheory = onOpenTheory,
            onOpenVehicle = onOpenVehicle,
        )
    }
}
