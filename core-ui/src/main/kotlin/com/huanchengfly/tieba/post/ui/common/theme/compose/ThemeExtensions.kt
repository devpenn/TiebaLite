package com.huanchengfly.tieba.post.ui.common.theme.compose

import androidx.compose.ui.graphics.Color

val ExtendedColors.pullRefreshIndicator: Color
    get() = if (ThemeRuntime.requireClassifier().isTranslucentTheme(theme)) {
        windowBackground
    } else {
        indicator
    }

val ExtendedColors.loadMoreIndicator: Color
    get() = if (ThemeRuntime.requireClassifier().isTranslucentTheme(theme)) {
        windowBackground
    } else {
        indicator
    }

val ExtendedColors.threadBottomBar: Color
    get() = if (ThemeRuntime.requireClassifier().isTranslucentTheme(theme)) {
        windowBackground
    } else {
        bottomBar
    }

val ExtendedColors.menuBackground: Color
    get() = if (ThemeRuntime.requireClassifier().isTranslucentTheme(theme)) {
        windowBackground
    } else {
        card
    }

val ExtendedColors.invertChipBackground: Color
    get() = if (ThemeRuntime.requireClassifier().isNightMode(theme)) primary.copy(alpha = 0.3f) else primary

val ExtendedColors.invertChipContent: Color
    get() = if (ThemeRuntime.requireClassifier().isNightMode(theme)) primary else onPrimary