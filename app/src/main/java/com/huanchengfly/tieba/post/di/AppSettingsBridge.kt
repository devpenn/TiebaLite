package com.huanchengfly.tieba.post.di

import android.content.Context
import androidx.compose.runtime.State
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.initializer.ThemeDelegate
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.activities.AppFontSizeActivity
import com.huanchengfly.tieba.post.activities.TranslucentThemeActivity
import com.huanchengfly.tieba.post.components.dialogs.CustomThemeDialog
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.ui.common.theme.compose.ThemeColorResolver
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.huanchengfly.tieba.post.ui.page.settings.SettingsBlockRepository
import com.huanchengfly.tieba.post.ui.page.settings.SettingsBridge
import com.huanchengfly.tieba.post.ui.page.settings.SettingsUpdateCheckResult
import com.huanchengfly.tieba.post.feature.misc.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AppIconUtil
import com.huanchengfly.tieba.post.utils.AppUpdater
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.ImageCacheUtil
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.launchUrl
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppSettingsBridge @Inject constructor() : SettingsBridge {
    override val versionName: String
        get() = BuildConfig.VERSION_NAME

    override val repoUrl: String
        get() = AppUpdater.REPO_URL

    override val themeState: State<String>
        get() = ThemeUtil.themeState

    override val customTheme: String
        get() = ThemeUtil.THEME_CUSTOM

    override val amoledDarkTheme: String
        get() = ThemeUtil.THEME_AMOLED_DARK

    override fun switchTheme(theme: String) {
        ThemeUtil.switchTheme(theme)
    }

    override fun setUseDynamicTheme(enabled: Boolean) {
        ThemeUtil.setUseDynamicTheme(enabled)
    }

    override fun isNightMode(theme: String): Boolean = ThemeUtil.isNightMode(theme)

    override fun isTranslucentTheme(theme: String): Boolean = ThemeUtil.isTranslucentTheme(theme)

    override fun customThemeColor(context: Context, attr: Int, theme: String): Int =
        ThemeDelegate.getColorByAttr(context, attr, theme)

    override fun showCustomThemeDialog(context: Context) {
        val primaryColor = customThemeColor(
            context,
            R.attr.colorPrimary,
            ThemeUtil.THEME_CUSTOM
        )
        CustomThemeDialog(context, primaryColor).show()
    }

    override fun openUrl(
        context: Context,
        navigator: DestinationsNavigator,
        url: String,
    ) {
        launchUrl(context, navigator, url)
    }

    override fun copySensitiveText(context: Context, text: String?) {
        TiebaUtil.copyText(context, text, isSensitive = true)
    }

    override fun avatarUrl(portrait: String?): String = StringUtil.getAvatarUrl(portrait)

    override fun imageCacheSize(context: Context): String = ImageCacheUtil.getCacheSize(context)

    override fun clearImageCache(context: Context) {
        ImageCacheUtil.clearImageAllCache(context)
    }

    override suspend fun checkForUpdate(context: Context): SettingsUpdateCheckResult =
        runCatching { AppUpdater.checkAndShow(context) }
            .getOrDefault(AppUpdater.CheckResult.FAILED)
            .toSettingsResult()

    override fun openLogin(navigator: DestinationsNavigator) {
        navigator.navigate(LoginPageDestination)
    }

    override fun openFontSizeSettings(context: Context) {
        context.goToActivity<AppFontSizeActivity>()
    }

    override fun openTranslucentThemeSettings(context: Context) {
        context.goToActivity<TranslucentThemeActivity>()
    }

    override fun applyAppIcon(icon: String, useThemedIcon: Boolean) {
        AppIconUtil.setIcon(icon = icon, isThemed = useThemedIcon)
    }
}

private fun AppUpdater.CheckResult.toSettingsResult() = when (this) {
    AppUpdater.CheckResult.UP_TO_DATE -> SettingsUpdateCheckResult.UP_TO_DATE
    AppUpdater.CheckResult.FAILED -> SettingsUpdateCheckResult.FAILED
    AppUpdater.CheckResult.HAS_UPDATE -> SettingsUpdateCheckResult.HAS_UPDATE
}

@Singleton
class AppSettingsBlockRepository @Inject constructor() : SettingsBlockRepository {
    override val blackList: List<Block>
        get() = BlockManager.blackList

    override val whiteList: List<Block>
        get() = BlockManager.whiteList

    override suspend fun addBlock(block: Block): Block = BlockManager.addBlock(block)

    override suspend fun removeBlock(id: Long) = BlockManager.removeBlock(id)
}
