package com.huanchengfly.tieba.post.feature.settings.navigation

import com.huanchengfly.tieba.post.ui.page.settings.featureSettingsDestinations
import com.ramcosta.composedestinations.spec.DestinationSpec

/** 稳定的 :app 聚合入口；底层导出保留旧行为包路径。 */
val exportedFeatureSettingsDestinations: List<DestinationSpec<*>> = featureSettingsDestinations
