package com.huanchengfly.tieba.post.ui.page.destinations

import com.huanchengfly.tieba.post.ui.page.search.destinations.SearchPageDestination as FeatureSearchPageDestination

/**
 * Keeps existing :app call sites compiling while SearchPage is owned by :feature-search.
 * New cross-feature code must use [com.huanchengfly.tieba.post.ui.widgets.compose.FeatureRoutes].
 */
typealias SearchPageDestination = FeatureSearchPageDestination
