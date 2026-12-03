package com.znaky.app.navigation

import android.Manifest
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.znaky.feature.car.CarHubRoute
import com.znaky.feature.car.CourseRoute
import com.znaky.feature.car.GlossaryRoute
import com.znaky.feature.car.OverviewRoute
import com.znaky.feature.learn.SignsRoute
import com.znaky.feature.visual.SituationsTopicRoute
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.feature.car.AnatomyRoute
import com.znaky.feature.car.CourseLessonRoute
import com.znaky.feature.car.carScreens
import com.znaky.core.designsystem.component.HomeBackdrop
import com.znaky.feature.exam.ExamIntroRoute
import com.znaky.feature.exam.ExamRoute
import com.znaky.feature.exam.examScreens
import com.znaky.feature.exam.navigateToExam
import com.znaky.feature.home.HomeRoute
import com.znaky.feature.home.HomeSection
import com.znaky.feature.home.LearnHubRoute
import com.znaky.feature.home.OnboardingRoute
import com.znaky.feature.home.TrainingRoute
import com.znaky.feature.home.homeScreen
import com.znaky.feature.home.hubScreens
import com.znaky.feature.home.onboardingScreen
import com.znaky.feature.learn.MarkingsRoute
import com.znaky.feature.learn.RuleSectionRoute
import com.znaky.feature.learn.RulesRoute
import com.znaky.feature.learn.SignSprintRoute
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
import com.znaky.feature.stats.StatsRoute
import com.znaky.feature.stats.PlanSettingsRoute
import com.znaky.feature.stats.statsScreen
import com.znaky.feature.visual.ExplainRoute
import com.znaky.feature.visual.SituationRoute
import com.znaky.feature.visual.SituationsRoute
import com.znaky.feature.visual.visualScreens

/** Two tabs: home with every section, and the profile with statistics and the exam plan. */
private enum class Tab(val label: String, @DrawableRes val icon: Int, val route: Any, val matches: (NavDestination) -> Boolean) {
    HOME("Головна", R.drawable.ph_house_simple_fill, HomeRoute, { it.hasRoute<HomeRoute>() }),
    PROFILE("Профіль", R.drawable.ph_user_circle_fill, StatsRoute, { it.hasRoute<StatsRoute>() }),
}

private fun NavDestination?.tab(): Tab? = this?.let { d -> Tab.entries.firstOrNull { it.matches(d) } }

/**
 * Screens that show the tab bar: the tabs themselves and the lists and hubs opened from home.
 * Reading a ПДР section, answering questions, exams, 3D playback and onboarding stay full screen.
 */
private fun NavDestination?.showsTabBar(): Boolean = this != null && (
    tab() != null ||
        hasRoute<LearnHubRoute>() || hasRoute<TrainingRoute>() || hasRoute<TopicsRoute>() ||
        hasRoute<RepetitionRoute>() || hasRoute<BookmarksRoute>() || hasRoute<RulesRoute>() ||
        hasRoute<SignsRoute>() || hasRoute<MarkingsRoute>() || hasRoute<SituationsRoute>() ||
        hasRoute<SituationsTopicRoute>() || hasRoute<CarHubRoute>() || hasRoute<GlossaryRoute>() ||
        hasRoute<OverviewRoute>() || hasRoute<CourseRoute>()
    )

/** Switches tabs the standard way: one copy of each tab, state kept when you come back. */
private fun NavController.openTab(tab: Tab) = navigate(
    tab.route,
    navOptions {
        popUpTo(HomeRoute) { saveState = true }
        launchSingleTop = true
        restoreState = true
    },
)

@Composable
fun ZnakyApp(appViewModel: AppViewModel = hiltViewModel()) {
    val done by appViewModel.onboardingDone.collectAsStateWithLifecycle()
    val c = ZnakyTheme.colors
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
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    // The tab bar floats over the content: it slides away while scrolling down and comes back on scroll up.
    var barShown by remember { mutableStateOf(true) }
    val destination = entry?.destination
    LaunchedEffect(destination) { barShown = true }
    val hideOnScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -6f) barShown = false else if (available.y > 6f) barShown = true
                return Offset.Zero
            }
        }
    }
    Box(Modifier.fillMaxSize().background(c.background).nestedScroll(hideOnScroll)) {
        NavHost(navController = navController, startDestination = startRoute, modifier = Modifier.fillMaxSize()) {
            val openSection: (HomeSection) -> Unit = { section ->
                when (section) {
                    HomeSection.EXAM -> navController.navigateToExam()
                    HomeSection.EXAM_INTRO -> navController.navigate(ExamIntroRoute)
                    HomeSection.TOPICS -> navController.navigate(TopicsRoute) { launchSingleTop = true }
                    HomeSection.PROGRESS -> navController.openTab(Tab.PROFILE)
                    HomeSection.LEARN -> navController.navigate(LearnHubRoute) { launchSingleTop = true }
                    HomeSection.TRAINING -> navController.navigate(TrainingRoute) { launchSingleTop = true }
                    HomeSection.SIGNS -> navController.navigate(SignsRoute)
                    HomeSection.RULES -> navController.navigate(RulesRoute())
                    HomeSection.MARKINGS -> navController.navigate(MarkingsRoute)
                    HomeSection.EXPLAIN -> navController.navigate(ExplainRoute)
                    HomeSection.CAR -> navController.navigate(OverviewRoute("car"))
                    HomeSection.SIGN_GAME -> navController.navigate(SignSprintRoute)
                    HomeSection.REPETITION -> navController.navigate(RepetitionRoute) { launchSingleTop = true }
                    HomeSection.MISTAKES -> navController.navigateToPractice(PracticeMode.MISTAKES)
                    HomeSection.BOOKMARKS -> navController.navigate(BookmarksRoute) { launchSingleTop = true }
                    HomeSection.RANDOM -> navController.navigateToPractice(PracticeMode.RANDOM)
                    HomeSection.ANATOMY -> navController.navigate(AnatomyRoute())
                    HomeSection.GLOSSARY -> navController.navigate(GlossaryRoute)
                    HomeSection.OFFICER -> navController.navigate(OfficerGuideRoute)
                    HomeSection.MOTO_COURSE -> navController.navigate(CourseRoute("moto"))
                    HomeSection.BOAT_COURSE -> navController.navigate(CourseRoute("boat"))
                    HomeSection.ANATOMY_MOTO -> navController.navigate(OverviewRoute("moto"))
                    HomeSection.ANATOMY_BOAT -> navController.navigate(OverviewRoute("boat"))
                    HomeSection.SITUATIONS -> navController.navigate(SituationsRoute)
                }
            }
            val openTopic: (String) -> Unit = { id ->
                when {
                    // «course:moto:gear» opens a chapter of the moto or boat course from the home book.
                    id.startsWith("course:") -> id.split(':').let { (_, course, chapter) -> navController.navigate(CourseLessonRoute(course, chapter)) }
                    else -> navController.navigateToTopic(id)
                }
            }
            val openReview: () -> Unit = { navController.navigateToReview() }
            onboardingScreen(
                onDone = {
                    navController.navigate(HomeRoute) { popUpTo(OnboardingRoute) { inclusive = true } }
                },
                onRequestNotifications = {
                    if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
            )
            homeScreen(onOpenSection = openSection, onOpenTopic = openTopic, onOpenReview = openReview)
            hubScreens(onOpenSection = openSection, onOpenTopic = openTopic, onOpenReview = openReview)
            practiceScreens(
                navController,
                onOpenSituation = { id -> navController.navigate(SituationRoute(id)) },
                onBack = { navController.popBackStack() },
                onOpenTopics = { navController.navigate(TopicsRoute) { launchSingleTop = true } },
            )
            examScreens(
                onStart = { navController.navigateToExam() },
                onExit = { navController.popBackStack() },
                // Replace the finished exam with a fresh one instead of stacking attempts.
                onRetry = { navController.navigateToExam(navOptions { popUpTo(ExamRoute) { inclusive = true } }) },
            )
            statsScreen(
                onTrainTopic = { navController.navigateToTopic(it) },
                onOpenPlan = { navController.navigate(PlanSettingsRoute) },
                onBack = { navController.popBackStack() },
                onOpenSaved = { navController.navigate(BookmarksRoute) { launchSingleTop = true } },
                onOpenRepetition = { navController.navigate(RepetitionRoute) { launchSingleTop = true } },
            )
            learnScreens(navController, onPractice = { topics, title, count, filter ->
                navController.navigate(PracticeRoute(mode = PracticeMode.TOPIC, topicId = topics, filter = filter, count = count, title = title))
            })
            visualScreens(
                navController,
                onOpenRule = { section -> navController.navigate(RuleSectionRoute(section)) },
                onOpenOfficer = { navController.navigate(OfficerGuideRoute) },
            )
            carScreens(
                navController,
                onTrainTopic = { navController.navigateToTopic(it) },
                onOpenRules = { course -> navController.navigate(if (course == "boat") RulesRoute(book = "boat") else RulesRoute(moto = true)) },
            )
        }
        AnimatedVisibility(
            destination.showsTabBar() && barShown,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            // Screens opened from home count as home.
            TabBar(currentTab ?: Tab.HOME) { navController.openTab(it) }
        }
    }
}

/**
 * One floating capsule with both tabs, no panel behind it: a filled icon and a short label,
 * the selected tab tinted. The capsule is a little see-through so the screen shows behind it.
 */
@Composable
private fun TabBar(current: Tab, onSelect: (Tab) -> Unit) {
    val dark = ZnakyTheme.colors.isDark
    val shape = RoundedCornerShape(36.dp)
    val capsule = if (dark) Color(0xCC2A2C31) else Color(0xB8FFFFFF)
    val active = if (dark) Color(0xFF9DB6E6) else Color(0xFF4F7ACE)
    val idle = if (dark) Color(0xFFA9ACB3) else Color(0xFF8C9098)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 10.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .shadow(if (dark) 14.dp else 10.dp, shape, ambientColor = Color(0x3328405A), spotColor = Color(0x3328405A))
                .clip(shape)
                .background(capsule)
                .border(1.dp, if (dark) Color(0x0FFFFFFF) else Color(0x99FFFFFF), shape)
                .padding(6.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Tab.entries.forEach { tab ->
                val selected = tab == current
                val color by animateColorAsState(if (selected) active else idle, label = "tabInk")
                val bg by animateColorAsState(if (selected) active.copy(alpha = 0.12f) else Color.Transparent, label = "tab")
                Column(
                    Modifier
                        .size(width = 96.dp, height = 56.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(bg)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(tab) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(painterResource(tab.icon), contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
                    Text(tab.label, style = ZnakyType.caption, color = color, maxLines = 1)
                }
            }
        }
    }
}
