package com.huanchengfly.tieba.post.utils

/**
 * 与既有偏好键绑定的默认值。
 * 值必须保持字面量不变，避免模块化后运行时偏好语义漂移。
 */
object PreferenceDefaults {
    const val APP_ICON_KEY = "app_icon"
    const val THEME_DEFAULT = "tieba"
    const val TRANSLUCENT_THEME_LIGHT = 0
}
