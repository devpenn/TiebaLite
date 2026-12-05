package com.huanchengfly.tieba.post.feature.main

/** Host-owned capabilities not yet available in shared contracts. */
object MainFeatureRuntime {
    var newCuidProvider: () -> String = { error("Cuid provider is not bound") }

    var isNightMode: () -> Boolean = { error("Night mode provider is not bound") }

    var switchNightMode: () -> Unit = { error("Night mode switcher is not bound") }

    fun newCuid(): String = newCuidProvider()
}
