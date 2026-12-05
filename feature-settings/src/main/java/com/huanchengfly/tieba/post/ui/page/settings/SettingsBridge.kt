package com.huanchengfly.tieba.post.ui.page.settings

import android.content.Context
import androidx.compose.runtime.State
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

enum class SettingsUpdateCheckResult {
    UP_TO_DATE,
    FAILED,
    HAS_UPDATE,
}

/**
 * feature-settings 与宿主专属平台能力之间的反向控制边界。
 * :app 负责绑定既有实现，feature 不允许反向依赖 :app。
 */
interface SettingsBridge {
    val versionName: String
    val repoUrl: String

    val themeState: State<String>
    val customTheme: String
    val amoledDarkTheme: String

    fun switchTheme(theme: String)
    fun setUseDynamicTheme(enabled: Boolean)
    fun isNightMode(theme: String): Boolean
    fun isTranslucentTheme(theme: String): Boolean
    fun customThemeColor(context: Context, attr: Int, theme: String): Int
    fun showCustomThemeDialog(context: Context)

    fun openUrl(context: Context, navigator: DestinationsNavigator, url: String)
    fun copySensitiveText(context: Context, text: String?)
    fun avatarUrl(portrait: String?): String

    fun imageCacheSize(context: Context): String
    fun clearImageCache(context: Context)
    suspend fun checkForUpdate(context: Context): SettingsUpdateCheckResult

    fun openLogin(navigator: DestinationsNavigator)
    fun openFontSizeSettings(context: Context)
    fun openTranslucentThemeSettings(context: Context)
    fun applyAppIcon(icon: String, useThemedIcon: Boolean)
}

interface SettingsBlockRepository {
    val blackList: List<com.huanchengfly.tieba.post.models.database.Block>
    val whiteList: List<com.huanchengfly.tieba.post.models.database.Block>

    suspend fun addBlock(block: com.huanchengfly.tieba.post.models.database.Block): com.huanchengfly.tieba.post.models.database.Block
    suspend fun removeBlock(id: Long)
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SettingsBridgeEntryPoint {
    fun settingsBridge(): SettingsBridge
    fun settingsBlockRepository(): SettingsBlockRepository
}

fun Context.settingsBridge(): SettingsBridge =
    dagger.hilt.android.EntryPointAccessors.fromApplication(
        applicationContext,
        SettingsBridgeEntryPoint::class.java
    ).settingsBridge()
