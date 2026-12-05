package com.huanchengfly.tieba.post.api.models.protos

import androidx.compose.ui.text.AnnotatedString
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.page.thread.SubPostItemData
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

val Post.subPosts: ImmutableList<SubPostItemData>
    get() = sub_post_list?.sub_post_list?.map {
        SubPostItemData(
            it.wrapImmutable(),
            it.getContentText(origin_thread_info?.author?.id)
        )
    }?.toImmutableList() ?: persistentListOf()
