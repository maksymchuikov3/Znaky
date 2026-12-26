package com.znaky.feature.practice

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object TopicsRoute

/** «Повторення»: what is due today and how questions travel to «Вивчено». */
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
    const val MISTAKES = "mistakes"
    const val BOOKMARKS = "bookmarks"

    /** What is left of today's lesson in the study plan. */
    const val PLAN = "plan"
}

/**
 * A practice session without a timer. [topicId] is used in [PracticeMode.TOPIC] and may list
 * several topics separated by commas (a whole ПДР section such as 33 spans several topics);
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

fun NavController.navigateToTopic(topicId: String) = navigate(PracticeRoute(mode = PracticeMode.TOPIC, topicId = topicId))

fun NavController.navigateToPractice(mode: String) = navigate(PracticeRoute(mode = mode))

fun NavGraphBuilder.practiceScreens(
    navController: NavController,
    onBack: () -> Unit,
    onOpenTopics: () -> Unit,
    /** Opens a saved «Ситуації в 3D» item by its situation id. */
    onOpenSituation: (String) -> Unit = {},
    /** Opens a theory page saved in the reader: book, section, page. */
    onOpenPage: (String, Int, Int) -> Unit = { _, _, _ -> },
    /** Opens a clause quoted in an explanation: ПДР section and point (null = the whole section). */
    onOpenTheory: (section: Int, point: String?) -> Unit = { _, _ -> },
) {
    composable<TopicsRoute> {
        TopicsScreen(onTopicClick = { navController.navigateToTopic(it) }, onBack = onBack)
    }
    composable<PracticeRoute> {
        PracticeScreen(onBack = onBack, onOpenTheory = { onOpenTheory(it.section, it.point) })
    }
    composable<RepetitionRoute> {
        RepetitionScreen(
            onBack = onBack,
            onStart = { navController.navigateToReview() },
            onMistakes = { navController.navigateToPractice(PracticeMode.MISTAKES) },
            onBookmarks = { navController.navigate(BookmarksRoute) },
            onWeakTopics = onOpenTopics,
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
