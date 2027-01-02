package com.znaky.feature.practice

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.domain.resume.StoredPractice
import com.znaky.core.model.isOtherTopic
import kotlinx.serialization.Serializable

@Serializable
data object TopicsRoute

/** «Повторення»: the session for today and what comes back over the week. */
@Serializable
data object RepetitionRoute

/** Saved questions. */
@Serializable
data object BookmarksRoute

/** Which questions a practice session takes. */
object PracticeMode {
    const val TOPIC = "topic"
    const val REVIEW = "review"
    const val RANDOM = "random"
    const val MISTAKES = StoredPractice.MISTAKES
    const val BOOKMARKS = "bookmarks"

    /** What is left of today's lesson in the study plan. */
    const val PLAN = "plan"
}

/** The [PracticeRoute.filter] of a topic session that depends on the answers given before. */
object TopicFilter {
    /** Not shown yet; the whole topic again once every question was shown. */
    const val NEW = "new:"

    /** The latest answer is wrong. Only in sessions saved by 0.1.62 and older. */
    const val MISTAKES = "wrong:"
}

/**
 * A practice session without a timer. [topicId] is used in [PracticeMode.TOPIC] and may list
 * several topics separated by commas (a whole ПДР section such as 33 spans several topics); in
 * [PracticeMode.REVIEW] it keeps the questions of that one topic;
 * [filter] narrows bookmarks to one exam block (null = all) and, in a topic session, keeps only
 * questions whose text contains it. [count] takes that many random questions (a short test);
 * [title] replaces the topic title in the header.
 */
@Serializable
data class PracticeRoute(
    val mode: String = PracticeMode.TOPIC,
    val topicId: String? = null,
    val filter: String? = null,
    val count: Int? = null,
    val title: String? = null,
)

fun NavController.navigateToTopics(navOptions: NavOptions? = null) = navigate(TopicsRoute, navOptions)

fun NavController.navigateToReview() = navigate(PracticeRoute(mode = PracticeMode.REVIEW))

/** Opens the test at once. A topic outside the sections of the Rules is long, so it goes on with the questions not shown yet. */
fun NavController.navigateToTopic(topicId: String) =
    navigate(PracticeRoute(mode = PracticeMode.TOPIC, topicId = topicId, filter = if (isOtherTopic(topicId)) TopicFilter.NEW else null))

/** With [once] a second quick tap on the same button does not open a second session. */
fun NavController.navigateToPractice(mode: String, once: Boolean = false) = navigate(PracticeRoute(mode = mode)) { launchSingleTop = once }

fun NavGraphBuilder.practiceScreens(
    navController: NavController,
    onBack: () -> Unit,
    onOpenTopics: () -> Unit,
    /** The lessons of a course without questions. */
    onOpenCourse: () -> Unit = {},
    /** Opens a saved «Ситуації в 3D» item by its situation id. */
    onOpenSituation: (String) -> Unit = {},
    /** Opens a theory page saved in the reader: book, section, page. */
    onOpenPage: (String, Int, Int) -> Unit = { _, _, _ -> },
    /** Opens a clause quoted in an explanation: its book, section and point (null = the whole section). */
    onOpenTheory: (RuleTarget) -> Unit = {},
    /** Opens «Будова» of a car or a motorcycle from a technical question. */
    onOpenVehicle: (kind: String) -> Unit = {},
    /** Opens another official question on the clause [ref]. */
    onOpenSimilar: (questionId: String, ref: String) -> Unit = { _, _ -> },
    /** From the result of a section or topic test: the next step of the course, and home. */
    onNext: (ResumeTarget) -> Unit = {},
    onHome: () -> Unit = {},
) {
    composable<TopicsRoute> {
        TopicsScreen(onTopicClick = { navController.navigateToTopic(it) }, onBack = onBack)
    }
    composable<PracticeRoute> {
        PracticeScreen(
            onBack = onBack,
            onOpenTheory = onOpenTheory,
            onOpenVehicle = onOpenVehicle,
            onSimilar = { onOpenSimilar(it.questionId, it.ref) },
            onNext = onNext,
            onHome = onHome,
        )
    }
    composable<RepetitionRoute> {
        RepetitionScreen(
            onBack = onBack,
            actions = RepetitionActions(
                onStart = { count, topicId -> navController.navigate(PracticeRoute(mode = PracticeMode.REVIEW, topicId = topicId, count = count)) },
                onExtra = { navController.navigateToPractice(PracticeMode.RANDOM) },
                onLesson = { navController.navigateToPractice(PracticeMode.PLAN) },
                onCourse = onOpenCourse,
                onMistakes = { navController.navigateToPractice(PracticeMode.MISTAKES) },
                onTopics = onOpenTopics,
            ),
        )
    }
    composable<BookmarksRoute> {
        BookmarksScreen(
            onBack = onBack,
            onOpenSituation = onOpenSituation,
            onOpenPage = onOpenPage,
            onStart = { filter -> navController.navigate(PracticeRoute(mode = PracticeMode.BOOKMARKS, filter = filter)) },
        )
    }
}
