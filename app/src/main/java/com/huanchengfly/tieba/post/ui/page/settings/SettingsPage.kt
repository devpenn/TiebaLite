package com.huanchengfly.tieba.post.ui.page.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.models.database.Account
import com.huanchengfly.tieba.post.ui.common.prefs.PrefsScreen
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.TextPref
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.AboutPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.AccountManagePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.BlockSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.CustomSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.GeneralSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HabitSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.OKSignSettingsPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Composable
internal fun LeadingIcon(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalContentColor provides ExtendedTheme.colors.primary) {
        content()
        Spacer(modifier = Modifier.width(56.dp))
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun NowAccountItem(
    account: Account?,
    modifier: Modifier = Modifier
) {
    val navigator = LocalNavigator.current
    if (account != null) {
        TextPref(
            title = stringResource(id = R.string.title_account_manage),
            summary = stringResource(id = R.string.summary_now_account, account.nameShow ?: account.name),
            enabled = true,
            onClick = { navigator.navigate(AccountManagePageDestination) },
            leadingIcon = {
                LeadingIcon {
                    Avatar(
                        data = StringUtil.getAvatarUrl(account.portrait),
                        size = Sizes.Small,
                        contentDescription = null
                    )
                }
            },
            modifier = modifier,
        )
    } else {
        TextPref(
            title = stringResource(id = R.string.title_account_manage),
            summary = stringResource(id = R.string.summary_not_logged_in),
            enabled = true,
            onClick = { navigator.navigate(LoginPageDestination) },
            leadingIcon = {
                LeadingIcon {
                    AvatarIcon(
                        icon = Icons.Rounded.AccountCircle,
                        size = Sizes.Small,
                        contentDescription = stringResource(id = R.string.title_new_account),
                        color = ExtendedTheme.colors.onChip,
                        backgroundColor = ExtendedTheme.colors.chip,
                    )
                }
            },
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Destination
@Composable
fun SettingsPage(
    navigator: DestinationsNavigator,
) {
    ProvideNavigator(navigator = navigator) {
        Scaffold(
            backgroundColor = Color.Transparent,
            topBar = {
                TitleCentredToolbar(
                    title = {
                        Text(
                            text = stringResource(id = R.string.title_settings),
                            fontWeight = FontWeight.Bold, style = MaterialTheme.typography.h6
                        )
                    },
                    navigationIcon = {
                        BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                    }
                )
            },
        ) {
            // PrefsScreen 的注册块不是 composable 上下文，分组标题需先在此解析
            val accountSectionTitle = stringResource(id = R.string.title_settings_section_account)
            val functionSectionTitle = stringResource(id = R.string.title_settings_section_function)
            val uiSectionTitle = stringResource(id = R.string.title_settings_section_ui)
            val appSectionTitle = stringResource(id = R.string.title_settings_section_app)

            PrefsScreen(
                dataStore = LocalContext.current.dataStore,
                dividerThickness = 0.dp,
                modifier = Modifier
                    .padding(it)
                    .fillMaxSize(),
            ) {
                prefsGroup(title = accountSectionTitle) {
                    prefsItem {
                        NowAccountItem(account = LocalAccount.current)
                    }
                }
                prefsGroup(title = functionSectionTitle) {
                    prefsItem {
                        TextPref(
                            title = stringResource(id = R.string.title_block_settings),
                            summary = stringResource(id = R.string.summary_block_settings),
                            leadingIcon = {
                                LeadingIcon {
                                    AvatarIcon(
                                        icon = ImageVector.vectorResource(id = R.drawable.ic_settings_block),
                                        size = Sizes.Small,
                                        contentDescription = null,
                                    )
                                }
                            },
                            darkenOnDisable = false,
                            onClick = { navigator.navigate(BlockSettingsPageDestination) }
                        )
                    }
                    prefsItem {
                        TextPref(
                            title = stringResource(id = R.string.title_oksign),
                            summary = stringResource(id = R.string.summary_settings_oksign),
                            leadingIcon = {
                                LeadingIcon {
                                    AvatarIcon(
                                        icon = ImageVector.vectorResource(id = R.drawable.ic_rocket_launch_black_24),
                                        size = Sizes.Small,
                                        contentDescription = null,
                                    )
                                }
                            },
                            darkenOnDisable = false,
                            onClick = {
                                navigator.navigate(OKSignSettingsPageDestination)
                            }
                        )
                    }
                }
                prefsGroup(title = uiSectionTitle) {
                    prefsItem {
                        TextPref(
                            title = stringResource(id = R.string.title_settings_custom),
                            summary = stringResource(id = R.string.summary_settings_custom),
                            leadingIcon = {
                                LeadingIcon {
                                    AvatarIcon(
                                        icon = ImageVector.vectorResource(id = R.drawable.ic_brush_black_24dp),
                                        size = Sizes.Small,
                                        contentDescription = null,
                                    )
                                }
                            },
                            darkenOnDisable = false,
                            onClick = { navigator.navigate(CustomSettingsPageDestination) }
                        )
                    }
                    prefsItem {
                        TextPref(
                            title = stringResource(id = R.string.title_settings_read_habit),
                            summary = stringResource(id = R.string.summary_settings_habit),
                            leadingIcon = {
                                LeadingIcon {
                                    AvatarIcon(
                                        icon = ImageVector.vectorResource(id = R.drawable.ic_dashboard_customize_black_24),
                                        size = Sizes.Small,
                                        contentDescription = null,
                                    )
                                }
                            },
                            darkenOnDisable = false,
                            onClick = { navigator.navigate(HabitSettingsPageDestination) }
                        )
                    }
                }
                prefsGroup(title = appSectionTitle) {
                    prefsItem {
                        TextPref(
                            title = stringResource(id = R.string.title_settings_general),
                            summary = stringResource(id = R.string.summary_settings_general),
                            leadingIcon = {
                                LeadingIcon {
                                    AvatarIcon(
                                        icon = ImageVector.vectorResource(id = R.drawable.ic_settings_24),
                                        size = Sizes.Small,
                                        contentDescription = null,
                                    )
                                }
                            },
                            darkenOnDisable = false,
                            onClick = {
                                navigator.navigate(GeneralSettingsPageDestination)
                            }
                        )
                    }
                    prefsItem {
                        TextPref(
                            title = stringResource(id = R.string.title_about),
                            summary = stringResource(id = R.string.tip_about, BuildConfig.VERSION_NAME),
                            leadingIcon = {
                                LeadingIcon {
                                    AvatarIcon(
                                        icon = Icons.Outlined.Info,
                                        size = Sizes.Small,
                                        contentDescription = null,
                                    )
                                }
                            },
                            darkenOnDisable = false,
                            onClick = {
                                navigator.navigate(AboutPageDestination)
                            }
                        )
                    }
                }
            }
        }
    }
}
