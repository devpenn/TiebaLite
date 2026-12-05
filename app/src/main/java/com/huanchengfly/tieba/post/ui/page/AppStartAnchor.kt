package com.huanchengfly.tieba.post.ui.page

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootNavGraph

/**
 * Permanent generator-visible anchor for the aggregated root graph.
 * Runtime start is selected by [AggregatedNavGraphs] and is feature-main's MainPage after migration.
 */
@RootNavGraph(start = true)
@Destination(start = true)
@Composable
fun AppStartAnchor() {
    Box(modifier = Modifier)
}
