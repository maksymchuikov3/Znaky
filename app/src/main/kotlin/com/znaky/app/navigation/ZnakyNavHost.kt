package com.znaky.app.navigation

import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import com.znaky.feature.car.CourseRoute
import com.znaky.feature.car.GlossaryRoute
import com.znaky.feature.car.OverviewRoute
import com.znaky.feature.learn.MedicineRoute
import com.znaky.feature.learn.SignsRoute
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navOptions
import com.znaky.app.AppViewModel
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.domain.resume.ResumeTarget
import com.znaky.core.model.PDR_BOOK
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.feature.car.vehicleOf
import com.znaky.feature.car.CourseLessonRoute
import com.znaky.feature.car.carScreens
import com.znaky.core.designsystem.component.HomeBackdrop
import com.znaky.feature.exam.ExamIntroRoute
import com.znaky.feature.exam.ExamRoute
import com.znaky.feature.exam.examScreens
import com.znaky.feature.exam.navigateToExam
import com.znaky.feature.exam.navigateToSimilar
import com.znaky.feature.home.HomeRoute
import com.znaky.feature.home.HomeSection
import com.znaky.feature.home.LearnHubRoute
import com.znaky.feature.home.OnboardingRoute
import com.znaky.feature.home.TrainingRoute
import com.znaky.feature.home.homeScreen
import com.znaky.feature.home.hubScreens
import com.znaky.feature.home.TourRoute
import com.znaky.feature.home.onboardingScreen
import com.znaky.feature.home.tourScreen
import com.znaky.feature.learn.MarkingsRoute
import com.znaky.feature.learn.ReaderRoute
import com.znaky.feature.learn.RuleSectionRoute
import com.znaky.feature.learn.RulesRoute
import com.znaky.feature.learn.WaterLightsRoute
import com.znaky.feature.learn.WaterQuestionsRoute
import com.znaky.feature.learn.WaterSituationsRoute
import com.znaky.feature.learn.WaterSignsRoute
import com.znaky.feature.learn.SignSprintRoute
import com.znaky.feature.learn.BoatGuideRoute
import com.znaky.feature.learn.GuideRoute
import com.znaky.feature.learn.OfficerGuideRoute
import com.znaky.feature.learn.learnScreens
import com.znaky.feature.practice.BookmarksRoute
import com.znaky.feature.practice.PracticeMode
import com.znaky.feature.practice.PracticeRoute
import com.znaky.feature.practice.RepetitionRoute
import com.znaky.feature.practice.TopicsRoute
import com.znaky.feature.practice.navigateToPractice
import com.znaky.feature.practice.navigateToReview
import com.znaky.feature.practice.navigateToTopic
import com.znaky.feature.practice.practiceScreens
import com.znaky.feature.stats.BackupRoute
import com.znaky.feature.stats.StatsRoute
import com.znaky.feature.stats.PlanSettingsRoute
import com.znaky.feature.stats.SettingsRoute
import com.znaky.feature.stats.SourceDocumentsRoute
import com.znaky.feature.stats.SourcesRoute
import com.znaky.feature.stats.PlanRoute
import com.znaky.feature.stats.statsScreen
import com.znaky.feature.visual.ExplainRoute
import com.znaky.feature.visual.SituationRoute
import com.znaky.feature.visual.SituationsRoute
import com.znaky.feature.visual.visualScreens
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** Three tabs: home with every section, the exam («Тест» of the boat course) with its plan and results, and the profile with the progress. */
private enum class Tab(val label: String, @DrawableRes val icon: Int, val route: Any, val matches: (NavDestination) -> Boolean) {
    HOME("Головна", R.drawable.ph_house_simple_fill, HomeRoute, { it.hasRoute<HomeRoute>() }),
    EXAM("Іспит", R.drawable.ph_timer_fill, ExamIntroRoute, { it.hasRoute<ExamIntroRoute>() }),
    PROFILE("Профіль", R.drawable.ph_user_circle_fill, StatsRoute, { it.hasRoute<StatsRoute>() }),
}

private fun NavDestination?.tab(): Tab? = this?.let { d -> Tab.entries.firstOrNull { it.matches(d) } }

/** Only the tabs themselves show the tab bar; every other screen, a running exam too, is full screen. */
private fun NavDestination?.showsTabBar(): Boolean = tab() != null

/** Switches tabs the standard way: one copy of each tab, state kept when you come back. */
private fun NavController.openTab(tab: Tab) = navigate(
    tab.route,
    navOptions {
        popUpTo(HomeRoute) { saveState = true }
        launchSingleTop = true
        restoreState = true
    },
)

/**
 * Opens «Іспит» from another screen (the plan, the profile): always the tab itself, never a screen left open above it,
 * and «Назад» leads home.
 */
private fun NavController.showExamTab() = navigate(ExamIntroRoute) {
    popUpTo(HomeRoute)
    launchSingleTop = true
}

@Composable
fun ZnakyApp(appViewModel: AppViewModel = hiltViewModel()) {
    val done by appViewModel.onboardingDone.collectAsStateWithLifecycle()
    val onlyTest by appViewModel.onlyTest.collectAsStateWithLifecycle()
    val c = ZnakyTheme.colors
    // While the home tiles are rearranged, their bar with «Готово» is in place of the tabs.
    var rearranging by remember { mutableStateOf(false) }
    // The start screen is decided once, when the setting is first read; finishing
    // onboarding later must not rebuild the navigation graph.
    val loaded = done != null
    val startRoute: Any? = remember(loaded) { if (!loaded) null else if (done == true) HomeRoute else OnboardingRoute }
    if (startRoute == null) {
        Box(Modifier.fillMaxSize().background(c.background))
        return
    }
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val currentTab = entry?.destination.tab()
    val destination = entry?.destination
    // The tab bar floats over the content and stays put while scrolling.
    Box(Modifier.fillMaxSize().background(c.background)) {
        NavHost(navController = navController, startDestination = startRoute, modifier = Modifier.fillMaxSize()) {
            // A second tap on the same entry does not stack a second copy of the screen.
            fun open(route: Any) = navController.navigate(route) { launchSingleTop = true }
            val openSection: (HomeSection) -> Unit = { section ->
                when (section) {
                    HomeSection.EXAM -> navController.navigateToExam()
                    HomeSection.EXAM_INTRO -> navController.showExamTab()
                    HomeSection.TOPICS -> open(TopicsRoute)
                    HomeSection.PROGRESS -> navController.openTab(Tab.PROFILE)
                    HomeSection.SETTINGS -> open(SettingsRoute)
                    HomeSection.LEARN -> open(LearnHubRoute)
                    HomeSection.TRAINING -> open(TrainingRoute)
                    HomeSection.SIGNS -> open(SignsRoute)
                    HomeSection.RULES -> open(RulesRoute())
                    HomeSection.MARKINGS -> open(MarkingsRoute)
                    HomeSection.EXPLAIN -> open(ExplainRoute)
                    HomeSection.CAR -> open(OverviewRoute("car"))
                    HomeSection.SIGN_GAME -> open(SignSprintRoute)
                    HomeSection.REPETITION -> open(RepetitionRoute)
                    HomeSection.MISTAKES -> navController.navigateToPractice(PracticeMode.MISTAKES, once = true)
                    HomeSection.BOOKMARKS -> open(BookmarksRoute)
                    HomeSection.RANDOM -> navController.navigateToPractice(PracticeMode.RANDOM, once = true)
                    HomeSection.ANATOMY -> open(OverviewRoute("car"))
                    HomeSection.GLOSSARY -> open(GlossaryRoute)
                    HomeSection.OFFICER -> open(OfficerGuideRoute)
                    HomeSection.DRIVING_BASICS -> open(GuideRoute)
                    HomeSection.MOTO_COURSE -> open(CourseRoute("moto"))
                    HomeSection.BOAT_COURSE -> open(CourseRoute("boat"))
                    HomeSection.BOAT_SIGNS -> open(WaterSignsRoute)
                    HomeSection.BOAT_LIGHTS -> open(WaterLightsRoute)
                    HomeSection.BOAT_BASICS -> open(BoatGuideRoute)
                    HomeSection.BOAT_SITUATIONS -> open(WaterSituationsRoute)
                    HomeSection.BOAT_QUESTIONS -> open(WaterQuestionsRoute)
                    HomeSection.ANATOMY_MOTO -> open(OverviewRoute("moto"))
                    HomeSection.ANATOMY_BOAT -> open(OverviewRoute("boat"))
                    HomeSection.SITUATIONS -> open(SituationsRoute)
                }
            }
            val openTopic: (String) -> Unit = { id ->
                when {
                    // «course:moto:gear» opens a chapter of the moto or boat course from the home book.
                    // «pdr:8:moto» is «Продовжити» on the theory tile: the first ПДР section not read yet.
                    id.startsWith("pdr:") -> id.split(':').let { parts ->
                        navController.navigate(RuleSectionRoute(parts[1].toInt(), moto = parts.getOrNull(2) == "moto"))
                    }
                    // The books of «Довідник правил»: «boat:all» and «psvv:all» are their contents.
                    id == "boat:all" -> navController.navigate(RulesRoute(book = "boat"))
                    id == "psvv:all" -> navController.navigate(RulesRoute(book = "psvv"))
                    id.startsWith("course:") -> id.split(':').let { (_, course, chapter) -> navController.navigate(CourseLessonRoute(course, chapter)) }
                    else -> navController.navigateToTopic(id)
                }
            }
            val openReview: () -> Unit = { navController.navigateToReview() }
            val openTheory: (RuleTarget) -> Unit = { t ->
                val point = t.point
                navController.navigate(
                    if (point != null) ReaderRoute(t.section, t.book, point = point, at = t.index, peek = true) else RuleSectionRoute(t.section, t.book, peek = true),
                )
            }
            // The contents stay under the section: «Назад» leads there, with signs, markings and the rest.
            fun openLesson(book: String, section: Any) {
                openSection(if (book == PDR_BOOK) HomeSection.RULES else HomeSection.LEARN)
                navController.navigate(section)
            }
            val openResume: (ResumeTarget) -> Unit = { target ->
                when (target) {
                    is ResumeTarget.Start -> target.lesson?.let { openLesson(it.book, RuleSectionRoute(it.section, it.book)) } ?: openSection(HomeSection.RULES)
                    is ResumeTarget.NextLesson -> openLesson(target.lesson.book, RuleSectionRoute(target.lesson.section, target.lesson.book))
                    is ResumeTarget.Reading -> with(target.place) {
                        // The view the section was read in last.
                        openLesson(book, if (asBook) ReaderRoute(section, book, point = point, at = index) else RuleSectionRoute(section, book, point = point, at = index))
                    }
                    // The test left halfway goes on, be it the short one or all questions of the section.
                    is ResumeTarget.SectionTest -> navController.navigate(
                        PracticeRoute(
                            topicId = target.practice?.topicId ?: target.questions.topicIds,
                            count = if (target.practice != null) target.practice?.count else target.questions.count,
                            title = "Тест · розділ ${target.lesson.section}",
                        ),
                    ) { launchSingleTop = true }
                    is ResumeTarget.BoatLesson -> {
                        openSection(HomeSection.BOAT_COURSE)
                        navController.navigate(CourseLessonRoute("boat", target.id, target.card))
                    }
                    is ResumeTarget.OtherTopic -> target.practice?.let {
                        navController.navigate(PracticeRoute(topicId = it.topicId, filter = it.filter, count = it.count, title = it.title)) { launchSingleTop = true }
                    } ?: navController.navigateToTopic(target.topic.id)
                    // The rules of the exam first, it starts from there.
                    ResumeTarget.Extra -> navController.showExamTab()
                }
            }
            onboardingScreen(
                onDone = { navController.navigate(TourRoute()) { popUpTo(OnboardingRoute) { inclusive = true } } },
                onRestore = { navController.navigate(BackupRoute(firstLaunch = true)) { launchSingleTop = true } },
            )
            tourScreen(onDone = { again ->
                if (again) navController.popBackStack() else navController.navigate(HomeRoute) { popUpTo<TourRoute> { inclusive = true } }
            })
            homeScreen(
                onOpenSection = openSection, onOpenTopic = openTopic, onResume = openResume, onOpenReview = openReview,
                onEditing = { rearranging = it },
            )
            hubScreens(onOpenSection = openSection, onOpenTopic = openTopic, onBack = { navController.popBackStack() }, onOpenReview = openReview)
            practiceScreens(
                navController,
                onOpenSituation = { id -> navController.navigate(SituationRoute(id)) },
                onOpenPage = { book, section, page -> navController.navigate(com.znaky.feature.learn.ReaderRoute(section, book, page, peek = true)) },
                onBack = { navController.popBackStack() },
                onOpenTopics = { navController.navigate(TopicsRoute) { launchSingleTop = true } },
                onOpenCourse = { openSection(HomeSection.BOAT_COURSE) },
                onOpenTheory = openTheory,
                onOpenVehicle = { kind -> navController.navigate(OverviewRoute(vehicleOf(kind))) { launchSingleTop = true } },
                onOpenSimilar = { id, ref -> navController.navigateToSimilar(id, ref) },
                // From a result the course goes on right from home, so «Назад» does not lead to the finished test.
                onNext = { target ->
                    navController.popBackStack(HomeRoute, inclusive = false)
                    openResume(target)
                },
                onHome = { navController.popBackStack(HomeRoute, inclusive = false) },
                onOpenMedicine = { open(MedicineRoute) },
            )
            examScreens(
                navController,
                onOpenVehicle = { kind -> navController.navigate(OverviewRoute(vehicleOf(kind))) { launchSingleTop = true } },
                onStart = { navController.navigateToExam(navOptions { launchSingleTop = true }) },
                onOpenPlan = { open(PlanRoute) },
                onOpenSettings = { open(SettingsRoute) },
                onHome = { navController.popBackStack(HomeRoute, inclusive = false) },
                onExit = { navController.popBackStack() },
                // Replace the finished exam with a fresh one instead of stacking attempts.
                onRetry = { navController.navigateToExam(navOptions { popUpTo(ExamRoute) { inclusive = true } }) },
                onOpenTheory = openTheory,
                // Too few questions for a ticket: back to where the exam was opened.
                onNoExam = { navController.popBackStack() },
            )
            statsScreen(
                onOpenBackup = { navController.navigate(BackupRoute()) { launchSingleTop = true } },
                onOpenCourse = { openSection(HomeSection.BOAT_COURSE) },
                onMock = { navController.showExamTab() },
                onResume = openResume,
                onTrainTopic = { navController.navigateToTopic(it) },
                onOpenPlan = { navController.navigate(PlanSettingsRoute) },
                onBack = { navController.popBackStack() },
                onLesson = { navController.navigateToPractice(PracticeMode.PLAN) },
                onMistakes = { navController.navigateToPractice(PracticeMode.MISTAKES, once = true) },
                onOpenRepetition = { navController.navigate(RepetitionRoute) { launchSingleTop = true } },
                onOpenSettings = { open(SettingsRoute) },
                onOpenTopics = { navController.navigate(TopicsRoute) { launchSingleTop = true } },
                onOpenSources = { open(SourcesRoute) },
                onOpenDocuments = { open(SourceDocumentsRoute) },
                onOpenTour = { open(TourRoute(again = true)) },
            )
            learnScreens(navController, onPractice = { topics, title, count, filter ->
                navController.navigate(PracticeRoute(mode = PracticeMode.TOPIC, topicId = topics, filter = filter, count = count, title = title))
            })
            visualScreens(
                navController,
                onOpenRule = { section, point -> navController.navigate(if (point.isNotEmpty()) ReaderRoute(section, point = point, peek = true) else RuleSectionRoute(section, peek = true)) },
                onOpenOfficer = { navController.navigate(OfficerGuideRoute) },
            )
            carScreens(
                navController,
                onTrainTopic = { navController.navigateToTopic(it) },
                onOpenRules = { navController.navigate(RulesRoute(moto = true)) },
                onOpenTheory = openTheory,
                onPractice = { topic, title, count, filter ->
                    navController.navigate(PracticeRoute(mode = PracticeMode.TOPIC, topicId = topic, filter = filter, count = count, title = title))
                },
            )
        }
        // The exam clock does not stop, so an unfinished exam opens at once instead of the home screen.
        LaunchedEffect(navController) {
            if (startRoute == HomeRoute && appViewModel.hasRunningExam() &&
                !navController.currentBackStackEntryFlow.first().destination.hasRoute<ExamRoute>()
            ) navController.navigateToExam(navOptions { launchSingleTop = true })
        }
        AnimatedVisibility(
            destination.showsTabBar() && !rearranging,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            TabBar(currentTab ?: Tab.HOME, onlyTest) { navController.openTab(it) }
        }
    }
}

/**
 * One floating capsule with the tabs, no panel behind it: a filled icon and a short label,
 * the selected tab tinted. The capsule is solid (opaque) so nothing shows through it.
 */
@Composable
private fun TabBar(current: Tab, onlyTest: Boolean, onSelect: (Tab) -> Unit) {
    val dark = ZnakyTheme.colors.isDark
    val shape = RoundedCornerShape(36.dp)
    val capsule = if (dark) Color(0xFF2A2C31) else Color(0xFFFFFFFF)
    val active = if (dark) Color(0xFF9DB6E6) else Color(0xFF4F7ACE)
    val density = LocalDensity.current
    val idle = if (dark) Color(0xFFA9ACB3) else Color(0xFF8C9098)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 10.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .shadow(if (dark) 14.dp else 10.dp, shape, ambientColor = Color(0x3328405A), spotColor = Color(0x3328405A))
                .clip(shape)
                .background(capsule)
                .border(1.dp, if (dark) Color(0x14FFFFFF) else Color(0xFFE7E9ED), shape)
                .padding(6.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Tab.entries.forEach { tab ->
                val selected = tab == current
                val color by animateColorAsState(if (selected) active else idle, label = "tabInk")
                val bg by animateColorAsState(if (selected) active.copy(alpha = 0.12f) else Color.Transparent, label = "tab")
                Column(
                    Modifier
                        .widthIn(min = 88.dp)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(bg)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(tab) })
                        .padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(painterResource(tab.icon), contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
                    // Three tabs have to fit a 320 dp screen with any phone font.
                    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.4f))) {
                        Text(if (onlyTest && tab == Tab.EXAM) "Тест" else tab.label, style = ZnakyType.caption, color = color, maxLines = 1)
                    }
                }
            }
        }
    }
}
