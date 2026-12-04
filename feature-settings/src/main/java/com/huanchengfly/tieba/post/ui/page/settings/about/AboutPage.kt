package com.huanchengfly.tieba.post.ui.page.settings.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Update
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.huanchengfly.tieba.post.feature.settings.R
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.prefs.PrefsScreen
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.SwitchPref
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.TextPref
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.LeadingIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.page.settings.SettingsUpdateCheckResult
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.ui.page.settings.settingsBridge
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch

/**
 * 关于页：品牌区（图标 + 版本，连点 7 次切换实验性功能）、更新入口、项目信息。
 */
@OptIn(ExperimentalMaterialApi::class)
@Destination
@Composable
fun AboutPage(
    navigator: DestinationsNavigator,
) {
    val coroutineScope = rememberCoroutineScope()
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = {
                    Text(
                        text = stringResource(id = R.string.title_about),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.h6
                    )
                },
                navigationIcon = {
                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                }
            )
        }
    ) { paddingValues ->
        val context = LocalContext.current
    val bridge = context.settingsBridge()
        var lastClickTime by remember { mutableLongStateOf(0L) }
        var clickCount by remember { mutableIntStateOf(0) }

        // PrefsScreen 的注册块不是 composable 上下文，分组标题需先在此解析
        val updateSectionTitle = stringResource(id = R.string.title_settings_section_update)
        val projectSectionTitle = stringResource(id = R.string.title_settings_section_project)

        PrefsScreen(
            dataStore = LocalContext.current.dataStore,
            dividerThickness = 0.dp,
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
        ) {
            // 品牌区：应用图标 + 版本文本（连点 7 次切换实验性功能）
            prefsItem {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                ) {
                    Image(
                        painter = rememberDrawablePainter(
                            drawable = LocalContext.current.getDrawable(
                                R.mipmap.ic_launcher_new
                            )
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(100.dp)
                    )
                    Text(
                        text = stringResource(id = R.string.tip_about, bridge.versionName),
                        style = MaterialTheme.typography.caption,
                        color = ExtendedTheme.colors.textSecondary,
                        modifier = Modifier.padding(top = 16.dp).clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                val currentTime = System.currentTimeMillis()
                                if (currentTime - lastClickTime < 500) {
                                    clickCount++
                                } else {
                                    clickCount = 1
                                }
                                lastClickTime = currentTime
                                if (clickCount >= 7) {
                                    clickCount = 0
                                    context.appPreferences.showExperimentalFeatures =
                                        !context.appPreferences.showExperimentalFeatures
                                    if (context.appPreferences.showExperimentalFeatures) {
                                        context.toastShort(R.string.toast_experimental_features_enabled)
                                    } else {
                                        context.toastShort(R.string.toast_experimental_features_disabled)
                                    }
                                }
                            }
                        )
                    )
                }
            }
            prefsGroup(title = updateSectionTitle) {
                prefsItem {
                    TextPref(
                        leadingIcon = {
                            LeadingIcon {
                                AvatarIcon(
                                    icon = Icons.Outlined.Update,
                                    size = Sizes.Small,
                                    contentDescription = null,
                                )
                            }
                        },
                        enabled = true,
                        title = stringResource(id = R.string.title_check_update),
                        onClick = {
                            coroutineScope.launch {
                                when (runCatching { bridge.checkForUpdate(context) }
                                    .getOrDefault(SettingsUpdateCheckResult.FAILED)) {
                                    SettingsUpdateCheckResult.UP_TO_DATE ->
                                        context.toastShort(R.string.toast_already_latest)
                                    SettingsUpdateCheckResult.FAILED ->
                                        context.toastShort(R.string.toast_check_update_failed)
                                    SettingsUpdateCheckResult.HAS_UPDATE -> Unit // 由全局弹窗展示
                                }
                            }
                        },
                        summary = stringResource(id = R.string.tip_check_update)
                    )
                }
                prefsItem {
                    SwitchPref(
                        leadingIcon = {
                            LeadingIcon {
                                AvatarIcon(
                                    icon = Icons.Outlined.Update,
                                    size = Sizes.Small,
                                    contentDescription = null,
                                )
                            }
                        },
                        key = "auto_check_update",
                        title = stringResource(id = R.string.title_auto_check_update),
                        defaultChecked = true,
                        summary = stringResource(id = R.string.tip_auto_check_update)
                    )
                }
            }
            prefsGroup(title = projectSectionTitle) {
                prefsItem {
                    TextPref(
                        leadingIcon = {
                            LeadingIcon {
                                AvatarIcon(
                                    icon = ImageVector.vectorResource(id = CoreUiR.drawable.ic_info_black_24),
                                    size = Sizes.Small,
                                    contentDescription = null,
                                )
                            }
                        },
                        enabled = true,
                        title = stringResource(id = R.string.source_code),
                        onClick = {
                            bridge.openUrl(context, navigator, bridge.repoUrl)
                        },
                        summary = bridge.repoUrl.removePrefix("https://")
                    )
                }
            }
        }
    }
}
