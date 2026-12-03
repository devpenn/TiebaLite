package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.utils.AppScope
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.utils.AppUpdater
import kotlinx.coroutines.launch

/**
 * 更新流程的全局弹窗宿主：挂在 Compose 树根部，观察 AppUpdater 的全局状态，
 * 统一以 app 风格弹窗展示「发现新版本」与下载进度。
 */
@Composable
fun AppUpdaterHost() {
    val context = LocalContext.current
    val downloadVersion = AppUpdater.downloadVersion
    val downloadPercent = AppUpdater.downloadPercent

    if (downloadVersion != null) {
        val progressState = rememberDialogState()
        LaunchedEffect(downloadVersion) { progressState.show() }
        Dialog(
            dialogState = progressState,
            cancelable = false,
            cancelableOnTouchOutside = false,
            title = { Text(text = stringResource(id = R.string.update_downloading, downloadVersion)) },
        ) {
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                LinearProgressIndicator(
                    progress = downloadPercent / 100f,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "$downloadPercent%")
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
        return
    }

    val info = AppUpdater.pendingUpdate ?: return
    val dialogState = rememberDialogState()
    LaunchedEffect(info.version) { dialogState.show() }
    Dialog(
        dialogState = dialogState,
        onDismiss = { AppUpdater.pendingUpdate = null },
        title = { Text(text = stringResource(id = R.string.update_available_title, info.version)) },
        buttons = {
            DialogPositiveButton(
                text = stringResource(id = R.string.update_action),
                onClick = {
                    AppUpdater.downloadVersion = info.version
                    AppUpdater.downloadPercent = 0
                    AppScope.launch {
                        runCatching { AppUpdater.download(context, info) }
                            .onSuccess {
                                AppUpdater.downloadVersion = null
                                AppUpdater.pendingUpdate = null
                            }
                            .onFailure {
                                AppUpdater.downloadVersion = null
                                context.toastShort(R.string.update_failed_title)
                            }
                    }
                },
            )
            DialogNegativeButton(
                text = stringResource(id = R.string.update_later),
                onClick = { AppUpdater.pendingUpdate = null },
            )
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Text(text = info.body ?: stringResource(id = R.string.update_no_notes))
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
