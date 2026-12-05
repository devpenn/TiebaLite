package com.huanchengfly.tieba.post.ui.page.settings.general

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.OfflineBolt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.feature.settings.R
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.prefs.PrefsScreen
import com.huanchengfly.tieba.post.ui.common.prefs.dependNot
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.SwitchPref
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.TextPref
import com.huanchengfly.tieba.post.ui.widgets.compose.LeadingIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.page.settings.settingsBridge
import com.huanchengfly.tieba.post.utils.TranslationUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 通用设置：链接打开方式、翻译接口、存储（图片缓存）。
 * 更新相关项已迁移至「关于」页。
 */
@OptIn(ExperimentalMaterialApi::class)
@Destination
@Composable
fun GeneralSettingsPage(
    navigator: DestinationsNavigator,
) {
    val coroutineScope = rememberCoroutineScope()
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = {
                    Text(
                        text = stringResource(id = R.string.title_settings_general),
                        fontWeight = FontWeight.Bold, style = MaterialTheme.typography.h6
                    )
                },
                navigationIcon = {
                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                }
            )
        },
    ) { paddingValues ->
        val snackbarHostState = LocalSnackbarHostState.current
        val context = LocalContext.current
    val bridge = context.settingsBridge()

        // 缓存大小：IO 线程统计；refreshCount 自增触发重新统计
        var cacheSize by remember { mutableStateOf("") }
        var refreshCount by remember { mutableIntStateOf(0) }
        LaunchedEffect(refreshCount) {
            cacheSize = withContext(Dispatchers.IO) {
                bridge.imageCacheSize(context)
            }
        }

        val translationEndpoint = remember {
            mutableStateOf(
                context.appPreferences.translationEndpoint
                    ?: TranslationUtil.DEFAULT_ENDPOINT
            )
        }
        val editEndpointDialogState = rememberDialogState()
        PromptDialog(
            onConfirm = {
                context.appPreferences.translationEndpoint = it
                translationEndpoint.value = it
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.toast_save_success))
                }
            },
            dialogState = editEndpointDialogState,
            initialValue = translationEndpoint.value,
            title = {
                Text(text = stringResource(id = R.string.title_translation_endpoint))
            }
        ) {
            Text(text = stringResource(id = R.string.tip_translation_endpoint))
        }
        // PrefsScreen 的注册块不是 composable 上下文，分组标题需先在此解析
        val linkSectionTitle = stringResource(id = R.string.title_settings_section_link)
        val functionSectionTitle = stringResource(id = R.string.title_settings_section_function)
        val storageSectionTitle = stringResource(id = R.string.title_settings_section_storage)

        PrefsScreen(
            dataStore = LocalContext.current.dataStore,
            dividerThickness = 0.dp,
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
        ) {
            prefsGroup(title = linkSectionTitle) {
                prefsItem {
                    SwitchPref(
                        leadingIcon = {
                            LeadingIcon {
                                AvatarIcon(
                                    icon = ImageVector.vectorResource(id = R.drawable.ic_chrome),
                                    size = Sizes.Small,
                                    contentDescription = null,
                                )
                            }
                        },
                        key = "use_webview",
                        title = stringResource(id = R.string.title_use_webview),
                        defaultChecked = true,
                        summary = {
                            if (it) stringResource(id = R.string.tip_use_webview_on)
                            else stringResource(id = R.string.tip_use_webview)
                        },
                    )
                }
                prefsItem {
                    SwitchPref(
                        leadingIcon = {
                            LeadingIcon {
                                AvatarIcon(
                                    icon = ImageVector.vectorResource(id = R.drawable.ic_today),
                                    size = Sizes.Small,
                                    contentDescription = null,
                                )
                            }
                        },
                        enabled = dependNot(key = "use_webview"),
                        key = "use_custom_tabs",
                        title = stringResource(id = R.string.title_use_custom_tabs),
                        defaultChecked = true,
                        summary = {
                            if (it) stringResource(id = R.string.tip_use_custom_tab_on)
                            else stringResource(id = R.string.tip_use_custom_tab)
                        },
                    )
                }
                prefsItem {
                    TextPref(
                        leadingIcon = {
                            LeadingIcon {
                                AvatarIcon(
                                    icon = ImageVector.vectorResource(id = CoreUiR.drawable.ic_link),
                                    size = Sizes.Small,
                                    contentDescription = null,
                                )
                            }
                        },
                        enabled = true,
                        title = stringResource(id = R.string.title_open_by_default),
                        onClick = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                                    Uri.parse("package:${context.packageName}")
                                ).addFlags(
                                    Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                                )
                            )
                        },
                        summary = stringResource(id = R.string.tip_open_by_default)
                    )
                }
            }
            prefsGroup(title = functionSectionTitle) {
                prefsItem {
                    TextPref(
                        leadingIcon = {
                            LeadingIcon {
                                AvatarIcon(
                                    icon = ImageVector.vectorResource(id = R.drawable.ic_dashboard_customize_black_24),
                                    size = Sizes.Small,
                                    contentDescription = null,
                                )
                            }
                        },
                        enabled = true,
                        title = stringResource(id = R.string.title_translation_endpoint),
                        onClick = { editEndpointDialogState.show() },
                        summary = translationEndpoint.value
                    )
                }
            }
            prefsGroup(title = storageSectionTitle) {
                prefsItem {
                    TextPref(
                        leadingIcon = {
                            LeadingIcon {
                                AvatarIcon(
                                    icon = Icons.Outlined.OfflineBolt,
                                    size = Sizes.Small,
                                    contentDescription = null,
                                )
                            }
                        },
                        enabled = true,
                        title = stringResource(id = R.string.title_clear_picture_cache),
                        onClick = {
                            coroutineScope.launch {
                                withContext(Dispatchers.IO) {
                                    bridge.clearImageCache(context)
                                }
                                refreshCount++
                                cacheSize = "0.0B"
                                snackbarHostState.showSnackbar(context.getString(R.string.toast_clear_picture_cache_success))
                            }
                        },
                        summary = stringResource(id = R.string.tip_cache, cacheSize)
                    )
                }
            }
        }
    }
}
