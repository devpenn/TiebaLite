package com.huanchengfly.tieba.post.ui.common.windowsizeclass

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

val LocalWindowSizeClass = staticCompositionLocalOf<WindowSizeClass> {
    WindowSizeClass.calculateFromSize(DpSize(0.dp, 0.dp))
}
