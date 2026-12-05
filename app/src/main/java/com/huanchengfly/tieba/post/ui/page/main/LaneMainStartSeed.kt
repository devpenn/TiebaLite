package com.huanchengfly.tieba.post.ui.page.main

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ramcosta.composedestinations.annotation.Destination

/**
 * Compose Destinations requires a start destination inside the :app KSP module.
 * Runtime startup still uses feature-main's [com.huanchengfly.tieba.post.ui.page.main.MainPage]
 * through AggregatedNavGraphs; this empty seed is only the generator-visible root anchor.
 */
@Destination(start = true)
@Composable
fun LaneMainStartSeed() {
    Box(modifier = Modifier)
}
