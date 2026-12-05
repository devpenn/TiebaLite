package com.huanchengfly.tieba.post.ui.page.forum.models

import androidx.compose.runtime.Immutable
import com.huanchengfly.tieba.post.HostDisplayRuntime
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.utils.BlockManager.shouldBlock
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@Immutable
data class ThreadItemData(
    val thread: ImmutableHolder<ThreadInfo>,
    val blocked: Boolean = thread.get { shouldBlock() },
    val hidden: Boolean = blocked && HostDisplayRuntime.context().appPreferences.hideBlockedContent,
)

fun List<ThreadItemData>.distinctById(): ImmutableList<ThreadItemData> {
    return distinctBy { it.thread.get { id } }.toImmutableList()
}
