package com.huanchengfly.tieba.post.ui.common.theme.compose

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import androidx.compose.material.Colors
import androidx.compose.material.ContentAlpha
import androidx.compose.material.MaterialTheme
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.core.ui.R
import com.huanchengfly.tieba.post.utils.compose.darken

@Stable
data class ExtendedColors(
    val theme: String,
    val isNightMode: Boolean,
    val primary: Color = Color.Unspecified,
    val onPrimary: Color = Color.Unspecified,
    val accent: Color = Color.Unspecified,
    val onAccent: Color = Color.Unspecified,
    val topBar: Color = Color.Unspecified,
    val onTopBar: Color = Color.Unspecified,
    val onTopBarSecondary: Color = Color.Unspecified,
    val onTopBarActive: Color = Color.Unspecified,
    val topBarSurface: Color = Color.Unspecified,
    val onTopBarSurface: Color = Color.Unspecified,
    val bottomBar: Color = Color.Unspecified,
    val bottomBarSurface: Color = Color.Unspecified,
    val onBottomBarSurface: Color = Color.Unspecified,
    val text: Color = Color.Unspecified,
    val textSecondary: Color = Color.Unspecified,
    val textDisabled: Color = Color.Unspecified,
    val background: Color = Color.Unspecified,
    val chip: Color = Color.Unspecified,
    val onChip: Color = Color.Unspecified,
    val unselected: Color = Color.Unspecified,
    val card: Color = Color.Unspecified,
    val floorCard: Color = Color.Unspecified,
    val divider: Color = Color.Unspecified,
    val shadow: Color = Color.Unspecified,
    val indicator: Color = Color.Unspecified,
    val windowBackground: Color = Color.Unspecified,
    val placeholder: Color = Color.Unspecified,
)

val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        ThemeDefaults.defaultTheme,
        false,
    )
}


@SuppressLint("ConflictingOnColor")
fun getColorPalette(
    darkTheme: Boolean,
    extendedColors: ExtendedColors
): Colors {
    val primaryColor = extendedColors.accent
    val secondaryColor = extendedColors.primary
    return if (darkTheme) {
        darkColors(
            primary = primaryColor,
            primaryVariant = primaryColor.darken(),
            secondary = secondaryColor,
            secondaryVariant = Color(0xFF3F310A),
            onSecondary = Color(0xFFFFFFFF),
            background = extendedColors.background,
            onBackground = extendedColors.text,
            surface = extendedColors.card,
        )
    } else {
        lightColors(
            primary = primaryColor,
            primaryVariant = primaryColor.darken(),
            secondary = secondaryColor,
            secondaryVariant = Color(0xFF000000),
            onSecondary = Color(0xFFFFFFFF),
            background = extendedColors.background,
            onBackground = extendedColors.text,
            surface = extendedColors.card,
        )
    }
}

private fun getDynamicColor(
    theme: String,
    tonalPalette: TonalPalette,
    toolbarUsePrimaryColor: Boolean,
): ExtendedColors {
    val isDarkColorPalette = ThemeRuntime.requireClassifier().isNightMode(theme)
    return if (isDarkColorPalette) {
        if (theme == ThemeRuntime.requireClassifier().amoledDarkTheme) {
            getBlackDarkDynamicColor(tonalPalette)
        } else {
            getDarkDynamicColor(tonalPalette)
        }
    } else {
        getLightDynamicColor(tonalPalette, toolbarUsePrimaryColor)
    }
}

private fun getDynamicTopBarColor(
    tonalPalette: TonalPalette,
    usePrimaryColor: Boolean,
): Color {
    val primaryColor = tonalPalette.primary40
    val backgroundColor = tonalPalette.neutralVariant99
    return if (usePrimaryColor) {
        primaryColor
    } else {
        backgroundColor
    }
}

private fun getDynamicOnTopBarColor(
    tonalPalette: TonalPalette,
    usePrimaryColor: Boolean,
): Color {
    val onPrimaryColor = tonalPalette.primary100
    val onBackgroundColor = tonalPalette.neutralVariant10
    return if (usePrimaryColor) {
        onPrimaryColor
    } else {
        onBackgroundColor
    }
}

private fun getDynamicOnTopBarSecondaryColor(
    tonalPalette: TonalPalette,
    usePrimaryColor: Boolean,
): Color {
    val primaryColor = tonalPalette.primary80
    val backgroundColor = tonalPalette.neutralVariant40
    return if (usePrimaryColor) {
        primaryColor
    } else {
        backgroundColor
    }
}

private fun getDynamicOnTopBarActiveColor(
    tonalPalette: TonalPalette,
    usePrimaryColor: Boolean,
): Color {
    val primaryColor = tonalPalette.primary100
    val backgroundColor = tonalPalette.neutralVariant0
    return if (usePrimaryColor) {
        primaryColor
    } else {
        backgroundColor
    }
}

private fun getDynamicTopBarSurfaceColor(
    tonalPalette: TonalPalette,
    usePrimaryColor: Boolean,
): Color {
    val primaryColor = tonalPalette.primary90
    val backgroundColor = tonalPalette.neutralVariant95
    return if (usePrimaryColor) {
        primaryColor
    } else {
        backgroundColor
    }
}

private fun getDynamicOnTopBarSurfaceColor(
    tonalPalette: TonalPalette,
    usePrimaryColor: Boolean,
): Color {
    val primaryColor = tonalPalette.primary10
    val backgroundColor = tonalPalette.neutralVariant30
    return if (usePrimaryColor) {
        primaryColor
    } else {
        backgroundColor
    }
}

private fun getLightDynamicColor(
    tonalPalette: TonalPalette,
    toolbarUsePrimaryColor: Boolean,
): ExtendedColors {
    return ExtendedColors(
        theme = "dynamic",
        isNightMode = false,
        primary = tonalPalette.primary40,
        onPrimary = tonalPalette.primary100,
        accent = tonalPalette.secondary40,
        onAccent = tonalPalette.secondary100,
        topBar = getDynamicTopBarColor(tonalPalette, toolbarUsePrimaryColor),
        onTopBar = getDynamicOnTopBarColor(tonalPalette, toolbarUsePrimaryColor),
        onTopBarSecondary = getDynamicOnTopBarSecondaryColor(tonalPalette, toolbarUsePrimaryColor),
        onTopBarActive = getDynamicOnTopBarActiveColor(tonalPalette, toolbarUsePrimaryColor),
        topBarSurface = getDynamicTopBarSurfaceColor(tonalPalette, toolbarUsePrimaryColor),
        onTopBarSurface = getDynamicOnTopBarSurfaceColor(tonalPalette, toolbarUsePrimaryColor),
        bottomBar = tonalPalette.neutralVariant99,
        bottomBarSurface = tonalPalette.neutralVariant95,
        onBottomBarSurface = tonalPalette.neutralVariant30,
        text = tonalPalette.neutralVariant10,
        textSecondary = tonalPalette.neutralVariant40,
        textDisabled = tonalPalette.neutralVariant70,
        background = tonalPalette.neutralVariant99,
        chip = tonalPalette.neutralVariant95,
        onChip = tonalPalette.neutralVariant40,
        unselected = tonalPalette.neutralVariant60,
        card = tonalPalette.neutralVariant99,
        floorCard = tonalPalette.neutralVariant95,
        divider = tonalPalette.neutralVariant95,
        shadow = tonalPalette.neutralVariant90,
        indicator = tonalPalette.neutralVariant95,
        windowBackground = tonalPalette.neutralVariant99,
        placeholder = tonalPalette.neutralVariant100,
    )
}

private fun getDarkDynamicColor(tonalPalette: TonalPalette): ExtendedColors {
    return ExtendedColors(
        theme = "dynamic",
        isNightMode = true,
        primary = tonalPalette.primary80,
        onPrimary = tonalPalette.primary10,
        accent = tonalPalette.secondary80,
        onAccent = tonalPalette.secondary20,
        topBar = tonalPalette.neutralVariant10,
        onTopBar = tonalPalette.neutralVariant90,
        onTopBarSecondary = tonalPalette.neutralVariant70,
        onTopBarActive = tonalPalette.neutralVariant100,
        topBarSurface = tonalPalette.neutralVariant20,
        onTopBarSurface = tonalPalette.neutralVariant70,
        bottomBar = tonalPalette.neutralVariant10,
        bottomBarSurface = tonalPalette.neutralVariant20,
        onBottomBarSurface = tonalPalette.neutralVariant70,
        text = tonalPalette.neutralVariant90,
        textSecondary = tonalPalette.neutralVariant70,
        textDisabled = tonalPalette.neutralVariant50,
        background = tonalPalette.neutralVariant10,
        chip = tonalPalette.neutralVariant20,
        onChip = tonalPalette.neutralVariant60,
        unselected = tonalPalette.neutralVariant40,
        card = tonalPalette.neutralVariant20,
        floorCard = tonalPalette.neutralVariant20,
        divider = tonalPalette.neutralVariant20,
        shadow = tonalPalette.neutralVariant20,
        indicator = tonalPalette.neutralVariant10,
        windowBackground = tonalPalette.neutralVariant10,
        placeholder = tonalPalette.neutralVariant50,
    )
}

private fun getBlackDarkDynamicColor(tonalPalette: TonalPalette): ExtendedColors {
    return ExtendedColors(
        theme = "dynamic",
        isNightMode = true,
        primary = tonalPalette.primary80,
        onPrimary = tonalPalette.primary10,
        accent = tonalPalette.secondary80,
        onAccent = tonalPalette.secondary20,
        topBar = tonalPalette.neutralVariant0,
        onTopBar = tonalPalette.neutralVariant90,
        onTopBarSecondary = tonalPalette.neutralVariant70,
        onTopBarActive = tonalPalette.neutralVariant100,
        topBarSurface = tonalPalette.neutralVariant10,
        onTopBarSurface = tonalPalette.neutralVariant70,
        bottomBar = tonalPalette.neutralVariant0,
        bottomBarSurface = tonalPalette.neutralVariant10,
        onBottomBarSurface = tonalPalette.neutralVariant70,
        text = tonalPalette.neutralVariant90,
        textSecondary = tonalPalette.neutralVariant70,
        textDisabled = tonalPalette.neutralVariant50,
        background = tonalPalette.neutralVariant0,
        chip = tonalPalette.neutralVariant10,
        onChip = tonalPalette.neutralVariant50,
        unselected = tonalPalette.neutralVariant40,
        card = tonalPalette.neutralVariant10,
        floorCard = tonalPalette.neutralVariant10,
        divider = tonalPalette.neutralVariant10,
        shadow = tonalPalette.neutralVariant10,
        indicator = tonalPalette.neutralVariant10,
        windowBackground = tonalPalette.neutralVariant0,
        placeholder = tonalPalette.neutralVariant50,
    )
}

/** 纯函数（无 Composable 状态读取），便于在 remember 缓存中使用 */
private fun getThemeColorForTheme(
    context: Context,
    theme: String,
    textAlphaHigh: Float,
    textAlphaMedium: Float,
): ExtendedColors {
    val nowTheme = ThemeRuntime.requireClassifier().getCurrentTheme(theme)
    val textColor =
        Color(ThemeRuntime.requireThemeResolver().getColorByAttr(context, R.attr.colorText, nowTheme))
    val bottomBarColor =
        Color(ThemeRuntime.requireThemeResolver().getColorByAttr(context, R.attr.colorNavBar, nowTheme))
    return ExtendedColors(
        theme = nowTheme,
        isNightMode = ThemeRuntime.requireClassifier().isNightMode(nowTheme),
        primary = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorNewPrimary,
                nowTheme
            )
        ),
        onPrimary = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorOnAccent,
                nowTheme
            )
        ),
        accent = Color(ThemeRuntime.requireThemeResolver().getColorByAttr(context, R.attr.colorAccent, nowTheme)),
        onAccent = Color(ThemeRuntime.requireThemeResolver().getColorByAttr(context, R.attr.colorOnAccent, nowTheme)),
        topBar = Color(ThemeRuntime.requireThemeResolver().getColorByAttr(context, R.attr.colorToolbar, nowTheme)),
        onTopBar = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorToolbarItem,
                nowTheme
            )
        ),
        onTopBarSecondary = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorToolbarItemSecondary,
                nowTheme
            )
        ),
        onTopBarActive = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorToolbarItemActive,
                nowTheme
            )
        ),
        topBarSurface = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorToolbarSurface,
                nowTheme
            )
        ),
        onTopBarSurface = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorOnToolbarSurface,
                nowTheme
            )
        ),
        bottomBar = bottomBarColor,
        bottomBarSurface = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorNavBarSurface,
                nowTheme
            )
        ),
        onBottomBarSurface = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorOnNavBarSurface,
                nowTheme
            )
        ),
        text = textColor.copy(alpha = textAlphaHigh),
        textSecondary = textColor.copy(alpha = textAlphaMedium),
        textDisabled = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.color_text_disabled,
                nowTheme
            )
        ),
        background = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorBackground,
                nowTheme
            )
        ),
        chip = Color(ThemeRuntime.requireThemeResolver().getColorByAttr(context, R.attr.colorChip, nowTheme)),
        onChip = Color(ThemeRuntime.requireThemeResolver().getColorByAttr(context, R.attr.colorOnChip, nowTheme)),
        unselected = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorUnselected,
                nowTheme
            )
        ),
        card = Color(ThemeRuntime.requireThemeResolver().getColorByAttr(context, R.attr.colorCard, nowTheme)),
        floorCard = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorFloorCard,
                nowTheme
            )
        ),
        divider = Color(ThemeRuntime.requireThemeResolver().getColorByAttr(context, R.attr.colorDivider, nowTheme)),
        shadow = Color(ThemeRuntime.requireThemeResolver().getColorByAttr(context, R.attr.shadow_color, nowTheme)),
        indicator = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorIndicator,
                nowTheme
            )
        ),
        windowBackground = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorWindowBackground,
                nowTheme
            )
        ),
        placeholder = Color(
            ThemeRuntime.requireThemeResolver().getColorByAttr(
                context,
                R.attr.colorPlaceholder,
                nowTheme
            )
        ),
    )
}

@Composable
@SuppressLint("NewApi")
fun TiebaLiteTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val classifier = ThemeRuntime.requireClassifier()
    val theme by remember { classifier.themeState }
    val isDynamicTheme by rememberPreferenceAsState(
        key = booleanPreferencesKey("useDynamicColorTheme"),
        defaultValue = false
    )
    val isDarkColorPalette by remember {
        derivedStateOf {
            ThemeRuntime.requireClassifier().isNightMode(theme)
                    || (ThemeRuntime.requireClassifier().isTranslucentTheme(theme) && theme.contains("light"))
        }
    }

    // 影响颜色计算的偏好：作为 remember key 保证色值变化时重算，
    // 其余重组直接复用上次结果（避免每次重组重算 ~30 个颜色 + getIdentifier）
    val customPrimaryColor by rememberPreferenceAsState(
        key = stringPreferencesKey("custom_primary_color"),
        defaultValue = ""
    )
    val translucentPrimaryColor by rememberPreferenceAsState(
        key = stringPreferencesKey("translucent_primary_color"),
        defaultValue = ""
    )
    val toolbarPrimaryColor by rememberPreferenceAsState(
        key = booleanPreferencesKey("custom_toolbar_primary_color"),
        defaultValue = false
    )
    val customStatusBarFontDark by rememberPreferenceAsState(
        key = booleanPreferencesKey("custom_status_bar_font_dark"),
        defaultValue = false
    )
    val translucentBackgroundTheme by rememberPreferenceAsState(
        key = intPreferencesKey("translucent_background_theme"),
        defaultValue = ThemeRuntime.requireClassifier().translucentLightThemeValue
    )

    val useDynamicTheme = isDynamicTheme && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    // ContentAlpha 是 composable getter，值在 remember 外读出后传入纯函数
    val textAlphaHigh = ContentAlpha.high
    val textAlphaMedium = ContentAlpha.medium

    val extendedColors = remember(
        theme, useDynamicTheme, isDarkColorPalette,
        customPrimaryColor, translucentPrimaryColor,
        toolbarPrimaryColor, customStatusBarFontDark, translucentBackgroundTheme,
        textAlphaHigh, textAlphaMedium,
    ) {
        if (!useDynamicTheme || ThemeRuntime.requireClassifier().isTranslucentTheme(theme)) {
            getThemeColorForTheme(context, theme, textAlphaHigh, textAlphaMedium)
        } else {
            getDynamicColor(theme, dynamicTonalPalette(context), toolbarPrimaryColor)
        }
    }

    val colors = getColorPalette(isDarkColorPalette, extendedColors)

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colors = colors,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}

object ExtendedTheme {
    val colors: ExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}
