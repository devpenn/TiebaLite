package com.huanchengfly.tieba.post.ui.page

import androidx.compose.material.ExperimentalMaterialApi
import com.huanchengfly.tieba.post.ui.page.settings.featureSettingsDestinations
import com.ramcosta.composedestinations.spec.NavGraphSpec

/**
 * :app 负责聚合 feature 模块导出的目的地。
 * feature-settings 只生成 TypedDestination，不生成 NavGraph，避免跨模块图抢占。
 */
object AggregatedNavGraphs {
    @OptIn(ExperimentalMaterialApi::class)
    val root: NavGraphSpec = object : NavGraphSpec {
        override val route: String = NavGraphs.root.route
        override val baseRoute: String = NavGraphs.root.baseRoute
        override val startRoute = NavGraphs.root.startRoute
        override val destinationsByRoute =
            NavGraphs.root.destinationsByRoute + featureSettingsDestinations.associateBy { it.route }
        override val nestedNavGraphs: List<NavGraphSpec> = emptyList()
    }
}
