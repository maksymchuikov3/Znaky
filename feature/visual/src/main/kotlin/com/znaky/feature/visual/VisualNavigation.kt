package com.znaky.feature.visual

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.znaky.feature.visual.situations.SituationScreen
import com.znaky.feature.visual.situations.SituationsHubScreen
import com.znaky.feature.visual.situations.SituationsTopicScreen
import kotlinx.serialization.Serializable

@Serializable data object ExplainRoute
@Serializable data object PriorityRoute
@Serializable data object OfficerRoute
/** «Ситуації в 3D»: the list of situations. */
@Serializable data object SituationsRoute
/** One situation; [set] is what «Далі» walks through: "" for all, "t:<TOPIC>" for a topic, "mistakes". */
@Serializable data class SituationRoute(val id: String, val set: String = "")
@Serializable data class SituationsTopicRoute(val topic: String)

fun NavGraphBuilder.visualScreens(navController: NavController, onOpenRule: (Int) -> Unit = {}) {
    val back: () -> Unit = { navController.popBackStack() }
    composable<ExplainRoute> {
        ExplainScreen(
            onBack = back,
            onOpenPriority = { navController.navigate(PriorityRoute) },
            onOpenOfficer = { navController.navigate(OfficerRoute) },
        )
    }
    composable<PriorityRoute> { PriorityScreen(onBack = back) }
    composable<OfficerRoute> { OfficerScreen(onBack = back) }
    composable<SituationsRoute> {
        SituationsHubScreen(
            onBack = back,
            onOpen = { id, set -> navController.navigate(SituationRoute(id, set)) },
            onOpenTopic = { navController.navigate(SituationsTopicRoute(it)) },
        )
    }
    composable<SituationsTopicRoute> { entry ->
        SituationsTopicScreen(
            topic = entry.toRoute<SituationsTopicRoute>().topic,
            onBack = back,
            onOpen = { id, set -> navController.navigate(SituationRoute(id, set)) },
        )
    }
    composable<SituationRoute> { entry ->
        val r = entry.toRoute<SituationRoute>()
        SituationScreen(startId = r.id, set = r.set, onBack = back, onOpenRule = onOpenRule)
    }
}
