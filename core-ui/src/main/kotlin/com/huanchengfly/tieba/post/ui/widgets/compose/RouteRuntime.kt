package com.huanchengfly.tieba.post.ui.widgets.compose

object RouteRuntime {
    var onNavigateForumSearch: () -> Unit = {}
    var onNavigateLogin: () -> Unit = {}
}

object HostUiRuntime {
    var statusBarColorTransformer: ((androidx.compose.ui.graphics.Color) -> androidx.compose.ui.graphics.Color) = { it }
}
