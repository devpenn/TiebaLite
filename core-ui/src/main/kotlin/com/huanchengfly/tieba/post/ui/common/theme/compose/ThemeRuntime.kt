package com.huanchengfly.tieba.post.ui.common.theme.compose

import android.content.Context
import androidx.compose.runtime.State
import com.huanchengfly.tieba.post.ui.common.theme.interfaces.ThemeSwitcher

object ThemeDefaults {
    const val defaultTheme: String = "default"
}

interface ThemeClassifier {
    val themeState: State<String>
    val defaultTheme: String
    val translucentLightTheme: String
    val translucentLightThemeValue: Int
    val amoledDarkTheme: String

    fun getCurrentTheme(theme: String): String
    fun isNightMode(theme: String): Boolean
    fun isTranslucentTheme(theme: String): Boolean
}

/**
 * Compose 层与宿主主题实现的边界。App 注入既有 ThemeDelegate/ThemeUtil，
 * 避免 core-ui 反向依赖 :app，同时保持初始化时序与原实现一致。
 */
interface ThemeColorResolver {
    fun getColorByAttr(context: Context, attrId: Int, theme: String): Int
}

object ThemeRuntime {
    var themeSwitcher: ThemeSwitcher? = null
    var themeResolver: ThemeColorResolver? = null
    var classifier: ThemeClassifier? = null

    fun requireThemeSwitcher(): ThemeSwitcher =
        checkNotNull(themeSwitcher) { "ThemeSwitcher is not initialized" }

    fun requireThemeResolver(): ThemeColorResolver =
        checkNotNull(themeResolver) { "ThemeColorResolver is not initialized" }

    fun requireClassifier(): ThemeClassifier =
        checkNotNull(classifier) { "ThemeClassifier is not initialized" }
}
