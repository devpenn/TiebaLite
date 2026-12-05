package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.getContentOnlyText
import com.huanchengfly.tieba.post.api.models.protos.getContentText
import com.huanchengfly.tieba.post.ui.models.SubPostItemData
import com.huanchengfly.tieba.post.arch.wrapImmutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.map

internal fun ImmutableList<PostItemData>.removeAt(index: Int): ImmutableList<PostItemData> =
    toMutableList().apply { removeAt(index) }.toImmutableList()

internal val Post.subPosts: ImmutableList<SubPostItemData>
get() {
    val threadAuthorId = origin_thread_info?.author?.id
    val floorOwnerId = author?.id
    return sub_post_list?.sub_post_list?.mapIndexed { index, subPost ->
        // 服务端未回填楼层号时，按预览顺序推导（1 起）。
        val floor = subPost.floor.takeIf { it > 0 } ?: (index + 1)
        SubPostItemData(
            subPost.wrapImmutable(),
            subPost.getContentText(threadAuthorId, "${floor}楼", floorOwnerId),
            floorLabel = "${floor}楼",
            floorOwner = floorOwnerId != null && subPost.author?.id == floorOwnerId,
        )
    }?.toImmutableList() ?: persistentListOf()
}
internal fun ThreadInfo.getNextPagePostId(
postIds: List<Long> = emptyList(),
sortType: Int = ThreadSortType.SORT_TYPE_DEFAULT
): Long {
val fetchedPostIds = pids.split(",")
    .filterNot { it.isBlank() }
    .map { it.toLong() }
if (sortType == ThreadSortType.SORT_TYPE_DESC) {
    return fetchedPostIds.firstOrNull() ?: 0
}
val nextPostIds = fetchedPostIds.filterNot { pid -> postIds.contains(pid) }
return if (nextPostIds.isNotEmpty()) nextPostIds.last() else 0
}
