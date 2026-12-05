package com.huanchengfly.tieba.post.feature.search.navigation

import com.ramcosta.composedestinations.spec.DestinationSpec
import com.huanchengfly.tieba.post.ui.page.search.featureSearchDestinations as searchDestinations

/** Lane 合并后由对应 feature 目的地列表填充；空列表保证 :app 可先预接线。 */
val featureSearchDestinations: List<DestinationSpec<*>> = searchDestinations
