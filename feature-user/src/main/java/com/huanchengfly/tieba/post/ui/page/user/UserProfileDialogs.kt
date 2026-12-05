package com.huanchengfly.tieba.post.ui.page.user

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.huanchengfly.tieba.post.api.models.PermissionListBean
import com.huanchengfly.tieba.post.feature.user.R as FeatureUserR
import com.huanchengfly.tieba.post.ui.common.prefs.widgets.TextPref
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.LeadingIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState

@ExperimentalMaterialApi
@Preview(showBackground = true)
@Composable
fun PreviewPermissionDialog() {
    val permissionSettingDialogDialogState = rememberDialogState()
    permissionSettingDialogDialogState.show()
    TiebaLiteTheme {
        PermissionSettingDialogM2(
            dialogState = permissionSettingDialogDialogState,
            initialPermissionList = PermissionListBean(1, 1, 1),
            onDismissRequest = {},
            onConfirm = {}
        )
    }
}

@ExperimentalMaterialApi
@Composable
fun PermissionSettingDialogM2(
    dialogState: DialogState,
    initialPermissionList: PermissionListBean,
    onDismissRequest: (() -> Unit)? = null,
    onConfirm: (PermissionListBean) -> Unit
) {
    var currentBean by remember(initialPermissionList) {
        mutableStateOf(initialPermissionList.copy())
    }
    ConfirmDialog(
        onConfirm = { onConfirm(currentBean) },
        dialogState = dialogState,
        onDismiss = onDismissRequest,
        title = {
            Text(
                stringResource(id = FeatureUserR.string.title_ban_interaction)
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. 禁止关注
            val followChecked = currentBean.follow == 1
            TextPref(
                title = stringResource(id = FeatureUserR.string.text_ban_interaction_follow),
                leadingIcon = {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.Block,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                },
                textColor = MaterialTheme.colors.onBackground,
                onClick = {
                    val next = !followChecked
                    currentBean = currentBean.copy(follow = if (next) 1 else 0)
                }
            ) {
                Switch(
                    checked = followChecked,
                    onCheckedChange = { isChecked ->
                        currentBean = currentBean.copy(follow = if (isChecked) 1 else 0)
                    }
                )
            }

            // 2. 禁止互动
            val interactChecked = currentBean.interact == 1
            TextPref(
                title = stringResource(id = FeatureUserR.string.text_ban_interaction_interact),
                leadingIcon = {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.Block,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                },
                textColor = MaterialTheme.colors.onBackground,
                summary = stringResource(id = FeatureUserR.string.tip_ban_interaction_interact),
                onClick = {
                    val next = !interactChecked
                    currentBean = currentBean.copy(interact = if (next) 1 else 0)
                }
            ) {
                Switch(
                    checked = interactChecked,
                    onCheckedChange = { isChecked ->
                        currentBean = currentBean.copy(interact = if (isChecked) 1 else 0)
                    }
                )
            }

            // 3. 禁止私信
            val chatChecked = currentBean.chat == 1
            TextPref(
                title = stringResource(id = FeatureUserR.string.text_ban_interaction_chat),
                leadingIcon = {
                    LeadingIcon {
                        AvatarIcon(
                            icon = Icons.Outlined.Block,
                            size = Sizes.Small,
                            contentDescription = null,
                        )
                    }
                },
                textColor = MaterialTheme.colors.onBackground,
                onClick = {
                    val next = !chatChecked
                    currentBean = currentBean.copy(chat = if (next) 1 else 0)
                }
            ) {
                Switch(
                    checked = chatChecked,
                    onCheckedChange = { isChecked ->
                        currentBean = currentBean.copy(chat = if (isChecked) 1 else 0)
                    }
                )
            }
        }
    }
}

