package com.huanchengfly.tieba.post.ui.widgets.compose

import android.content.Context
import android.content.Intent

/** Host-only user actions exposed to feature modules without reverse dependencies. */
object HostActionRuntime {
    var copyText: (Context, String) -> Unit = { _, _ -> }
    var shareText: (Context, String, String?) -> Unit = { _, _, _ -> }
    var startSign: (Context) -> Unit = {}
    var reportPost: (Context, String, (String) -> Unit) -> Unit = { _, _, _ -> }
    var pinShortcut: suspend (Context, String, String, String, Intent, () -> Unit, (String) -> Unit) -> Unit =
        { _, _, _, _, _, _, _ -> }

    fun copy(context: Context, text: String) = copyText(context, text)
    fun share(context: Context, text: String, title: String? = null) = shareText(context, text, title)
    fun sign(context: Context) = startSign(context)
    fun report(context: Context, postId: String, onReportUrl: (String) -> Unit) = reportPost(context, postId, onReportUrl)

    suspend fun pin(
        context: Context,
        shortcutId: String,
        iconImageUri: String,
        label: String,
        shortcutIntent: Intent,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {},
    ) = pinShortcut(context, shortcutId, iconImageUri, label, shortcutIntent, onSuccess, onFailure)
}
