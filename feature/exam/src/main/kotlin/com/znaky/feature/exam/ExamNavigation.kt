package com.znaky.feature.exam

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** Exam tab: rules of the exam and a start button. */
@Serializable
data object ExamIntroRoute

/** A running exam attempt; shows the result screen when finished. */
@Serializable
data object ExamRoute

fun NavController.navigateToExam(navOptions: NavOptions? = null) = navigate(ExamRoute, navOptions)

/**
 * [onOpenTheory] opens the Rules from the mistakes review: a point ("9.4") in the reader, or the
 * whole section when [point] is null.
 */
fun NavGraphBuilder.examScreens(
    onStart: () -> Unit,
    onExit: () -> Unit,
    onRetry: () -> Unit,
    onOpenTheory: (section: Int, point: String?) -> Unit,
) {
    composable<ExamIntroRoute> { ExamIntroScreen(onStart = onStart, onBack = onExit) }
    composable<ExamRoute> { ExamScreen(onExit = onExit, onRetry = onRetry, onOpenTheory = onOpenTheory) }
}
