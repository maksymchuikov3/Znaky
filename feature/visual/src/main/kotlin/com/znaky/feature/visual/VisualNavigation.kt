package com.znaky.feature.visual

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.znaky.feature.visual.situations.SituationScreen
import com.znaky.feature.visual.situations.SituationsHubScreen
import kotlinx.serialization.Serializable

@Serializable data object ExplainRoute
@Serializable data object PriorityRoute
@Serializable data object OfficerRoute
/** «Ситуації в 3D»: the list of situations. */
@Serializable data object SituationsRoute
@Serializable data class SituationRoute(val id: String)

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
    composable<SituationsRoute> { SituationsHubScreen(onBack = back, onOpen = { navController.navigate(SituationRoute(it)) }) }
    composable<SituationRoute> { entry ->
        SituationScreen(startId = entry.toRoute<SituationRoute>().id, onBack = back, onOpenRule = onOpenRule)
    }
}
