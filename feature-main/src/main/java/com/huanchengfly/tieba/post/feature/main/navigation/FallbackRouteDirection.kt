package com.huanchengfly.tieba.post.feature.main.navigation

import com.ramcosta.composedestinations.spec.Direction

data class FallbackRouteDirection(
    private val rawRoute: String,
) : Direction {
    override val route: String = rawRoute
}

fun String.routeDirection(): Direction = FallbackRouteDirection(this)
