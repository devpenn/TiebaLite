package com.huanchengfly.tieba.post.ui.page.webview

import android.content.Context

/** Host-only WebView capabilities: system permissions and custom permission prompts. */
object MiscWebViewRuntime {
    const val PERMISSION_LOCATION = 0
    const val PERMISSION_START_APP = 1
    const val PERMISSION_CLIPBOARD_COPY = 2

    /**
     * 待总控绑定：App 侧接 PermissionUtils.askPermission。
     */
    var askPermission: (
        context: Context,
        permissions: List<String>,
        description: String,
        onGranted: () -> Unit,
        onDenied: () -> Unit,
    ) -> Unit = { _, _, _, _, _ -> }

    /**
     * 待总控绑定：App 侧接 PermissionDialog + SharedPreferences 持久化。
     */
    var showPermissionDialog: (
        context: Context,
        permissionId: Int,
        data: String,
        title: String,
        iconRes: Int,
        onGranted: (remember: Boolean) -> Unit,
        onDenied: (remember: Boolean) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _ -> }

    fun ask(
        context: Context,
        permissions: List<String>,
        description: String,
        onGranted: () -> Unit,
        onDenied: () -> Unit = {},
    ) = askPermission(context, permissions, description, onGranted, onDenied)

    fun permissionDialog(
        context: Context,
        permissionId: Int,
        data: String,
        title: String,
        iconRes: Int,
        onGranted: (remember: Boolean) -> Unit = {},
        onDenied: (remember: Boolean) -> Unit = {},
    ) = showPermissionDialog(
        context,
        permissionId,
        data,
        title,
        iconRes,
        onGranted,
        onDenied,
    )

}
