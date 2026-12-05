package com.huanchengfly.tieba.post.ui.page.webview

import android.content.Intent
import com.huanchengfly.tieba.post.utils.AppScope
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent

data class MiscLaunchActivityRequest(
    val requesterId: String,
    val intent: Intent,
)

fun launchMiscActivityForResult(
    requesterId: String,
    intent: Intent,
) {
    AppScope.emitGlobalEvent(
        GlobalEvent.StartActivityForResult(requesterId, intent)
    )
}
