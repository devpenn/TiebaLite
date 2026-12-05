package com.huanchengfly.tieba.post.ui.page

import androidx.compose.material.ExperimentalMaterialApi
import com.huanchengfly.tieba.post.feature.forum.navigation.featureForumDestinations
import com.huanchengfly.tieba.post.feature.main.navigation.featureMainDestinations
import com.huanchengfly.tieba.post.feature.misc.navigation.featureMiscDestinations
import com.huanchengfly.tieba.post.ui.widgets.compose.FeatureRoutes
import com.huanchengfly.tieba.post.feature.search.navigation.featureSearchDestinations
import com.huanchengfly.tieba.post.feature.settings.navigation.exportedFeatureSettingsDestinations
import com.huanchengfly.tieba.post.feature.thread.navigation.featureThreadDestinations
import com.huanchengfly.tieba.post.feature.user.navigation.featureUserDestinations
import com.ramcosta.composedestinations.spec.DestinationSpec
import com.ramcosta.composedestinations.spec.NavGraphSpec

/**
 * :app 负责聚合 feature 模块导出的目的地。
 * feature 只生成 TypedDestination，不生成 NavGraph，避免跨模块图抢占。
 */
object AggregatedNavGraphs {
    @OptIn(ExperimentalMaterialApi::class)
    val root: NavGraphSpec = object : NavGraphSpec {
        override val route: String = NavGraphs.root.route
        override val baseRoute: String = NavGraphs.root.baseRoute
        // Main 页迁移后固定使用 feature-main 导出的 MainPage；迁移前回落到 app start。
        override val startRoute =
            featureMainDestinations.firstOrNull { it.route == FeatureRoutes.MAIN }
                ?: NavGraphs.root.startRoute
        override val destinationsByRoute: Map<String, DestinationSpec<*>> =
            NavGraphs.root.destinationsByRoute + (
                exportedFeatureSettingsDestinations +
                    featureMainDestinations +
                    featureForumDestinations +
                    featureUserDestinations +
                    featureSearchDestinations +
                    featureMiscDestinations +
                    featureThreadDestinations
                ).associateBy { it.route }
        override val nestedNavGraphs: List<NavGraphSpec> = emptyList()
    }
}
