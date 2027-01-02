package com.znaky.feature.learn

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

@Serializable data object SignsRoute
@Serializable data class SignCardsRoute(val group: String, val startCode: String? = null)
@Serializable data object SignSprintRoute
/** [book]: «pdr» or «boat» (see [PdrText]); [moto] marks the points about motorcycles. */
@Serializable data class RulesRoute(val book: String = "pdr", val moto: Boolean = false)
/**
 * A section of a book «Як книга»: the whole text page by page, opened from «Пункти» ([RuleSectionRoute]). [point] («9.4») and [at] (its position in the
 * section) open it on that point, where reading stopped or e.g. from the exam mistakes review.
 * [peek]: a rule opened for a look, e.g. from an explanation; the place where reading stopped stays as it was.
 */
@Serializable data class ReaderRoute(
    val section: Int, val book: String = "pdr", val page: Int = -1, val point: String = "", val at: Int = -1, val peek: Boolean = false,
    val moto: Boolean = false,
)
/**
 * The same section in the general view «Пункти»: sections open in it, «Як книга» is one tap away (Maks, 2027-01-02).
 * [point], [at] and [peek] as in [ReaderRoute].
 */
@Serializable data class RuleSectionRoute(
    val section: Int, val book: String = "pdr", val moto: Boolean = false, val point: String = "", val at: Int = -1, val peek: Boolean = false,
)
@Serializable data object MarkingsRoute
/** «Знаки й сигнали» of the skipper course (annexes 4 and 5) and the game over them. */
@Serializable data object WaterSignsRoute
@Serializable data object WaterSignsGameRoute
/** «Вогні суден»: the figures of annex 1 as a test. */
@Serializable data object WaterLightsRoute
/** «Усі питання» of the skipper course: the whole official list, with or without a proven answer. */
@Serializable data object WaterQuestionsRoute
/** «Ситуації на воді»: who gives way, each answer with its clause. */
@Serializable data object WaterSituationsRoute
/** The traffic officer's signals (п. 8.8–8.11), laid out like the sign catalogue. */
@Serializable data object OfficerGuideRoute
/** «Основи керування ТЗ»: the contents of our own guide; its chapters open in the reader. */
@Serializable data object GuideRoute
/** «Основи судноводіння»: the same for skippers of small craft. */
@Serializable data object BoatGuideRoute
/** «Медицина»: first aid after a crash. */
@Serializable data object MedicineRoute

/**
 * Opens a practice run: [topics] is one topic id or a comma list, [count] limits the questions
 * (null = all), [filter] keeps only questions whose text contains it.
 */
typealias OpenPractice = (topics: String, title: String, count: Int?, filter: String?) -> Unit

fun NavGraphBuilder.learnScreens(
    navController: NavController,
    onPractice: OpenPractice,
) {
    val back: () -> Unit = { navController.popBackStack() }
    composable<SignsRoute> {
        SignsScreen(
            onBack = back,
            onOpenCards = { group, code -> navController.navigate(SignCardsRoute(group, code)) },
            onPlay = { navController.navigate(SignSprintRoute) },
        )
    }
    composable<SignCardsRoute> { entry ->
        val route = entry.toRoute<SignCardsRoute>()
        SignCardsScreen(route.group, route.startCode, onBack = back)
    }
    composable<WaterSignsRoute> {
        WaterSignsScreen(
            onBack = back,
            onPlay = { navController.navigate(WaterSignsGameRoute) },
            onOpenPoint = { navController.navigate(ReaderRoute(it.section, "psvv", point = it.index, at = it.at, peek = true)) },
        )
    }
    composable<WaterSignsGameRoute> { WaterSignsGameScreen(onBack = back) }
    composable<WaterLightsRoute> {
        WaterLightsScreen(
            onBack = back,
            onOpenPoint = { section, figure -> navController.navigate(ReaderRoute(section, "psvv", point = "Рис. ${figure.n}", at = figure.at, peek = true)) },
        )
    }
    composable<WaterSituationsRoute> {
        WaterSituationsScreen(
            onBack = back,
            onOpenPoint = { navController.navigate(ReaderRoute(it.section, it.book, point = it.point, at = it.at, peek = true)) },
        )
    }
    composable<WaterQuestionsRoute> {
        WaterQuestionsScreen(onBack = back, onPractice = { onPractice(BOAT_TOPICS, "Питання з відповіддю", null, null) })
    }
    composable<SignSprintRoute> { SignSprintScreen(onBack = back) }
    composable<RulesRoute> { entry ->
        val r = entry.toRoute<RulesRoute>()
        RulesScreen(
            r.book,
            r.moto,
            onBack = back,
            onOpen = { navController.navigate(RuleSectionRoute(it, r.book, r.moto)) },
            onOpenPoint = { section, point, at -> navController.navigate(RuleSectionRoute(section, r.book, r.moto, point, at)) },
            onOpenSigns = { navController.navigate(SignsRoute) },
            onOpenMarkings = { navController.navigate(MarkingsRoute) },
            onOpenOfficer = { navController.navigate(OfficerGuideRoute) },
            onOpenMedicine = { navController.navigate(MedicineRoute) },
            onOpenGuide = { navController.navigate(GuideRoute) },
        )
    }
    composable<ReaderRoute> { entry ->
        val r = entry.toRoute<ReaderRoute>()
        ReaderScreen(
            r.section, r.book, onBack = back, startPage = r.page, startPoint = r.point, startIndex = r.at, peek = r.peek,
            onTest = { onPractice(it.topics, it.title, it.count, it.filter) },
            // The next section takes the place of this one: «Назад» leads to the contents.
            onOpenSection = { navController.navigate(ReaderRoute(it, r.book, moto = r.moto)) { popUpTo<ReaderRoute> { inclusive = true } } },
            // The two views of a section replace each other, so «Назад» leaves the section from either.
            onPoints = { section, point, at ->
                navController.navigate(RuleSectionRoute(section, r.book, r.moto, point, at, r.peek)) { popUpTo<ReaderRoute> { inclusive = true } }
            },
        )
    }
    composable<RuleSectionRoute> { entry ->
        val r = entry.toRoute<RuleSectionRoute>()
        RuleSectionScreen(
            r.section, r.book, r.moto, onBack = back,
            onTest = { onPractice(it.topics, it.title, it.count, it.filter) },
            onOpenSign = { group, code -> navController.navigate(SignCardsRoute(group, code)) },
            onOpenMarkings = { navController.navigate(MarkingsRoute) },
            onOpenSection = { navController.navigate(RuleSectionRoute(it, r.book, r.moto)) { popUpTo<RuleSectionRoute> { inclusive = true } } },
            onRead = { point, at ->
                navController.navigate(ReaderRoute(r.section, r.book, point = point, at = at, peek = r.peek, moto = r.moto)) { popUpTo<RuleSectionRoute> { inclusive = true } }
            },
            startPoint = r.point, startAt = r.at, peek = r.peek,
        )
    }
    composable<MarkingsRoute> {
        MarkingsScreen(onBack = back, onTest = { onPractice("tr-34", "Тест · розмітка", null, null) })
    }
    composable<OfficerGuideRoute> {
        OfficerScreen(onBack = back, onTest = { onPractice("tr-08", "Тест · регулювальник", null, "егулювальник") })
    }
    composable<GuideRoute> {
        GuideScreen(PdrText.GUIDE, onBack = back, onOpen = { navController.navigate(ReaderRoute(it, PdrText.GUIDE)) })
    }
    composable<BoatGuideRoute> {
        GuideScreen(PdrText.BOAT_GUIDE, onBack = back, onOpen = { navController.navigate(ReaderRoute(it, PdrText.BOAT_GUIDE)) })
    }
    composable<MedicineRoute> {
        MedicineScreen(onBack = back, onTest = { onPractice("fa-37", "Тест · домедична допомога", null, null) })
    }
}
