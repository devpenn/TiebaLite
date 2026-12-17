package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.getContentOnlyText
import com.huanchengfly.tieba.post.api.models.protos.getContentText
import com.huanchengfly.tieba.post.api.models.protos.pbPage.PbPageResponseData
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

/**
 * 热门排序的首页必须按 pn=1 请求：pn=0 时服务端会忽略热门并回落正序。
 */
internal fun firstPageForSort(sortType: Int, page: Int): Int =
    if (page == 0 && sortType == ThreadSortType.SORT_TYPE_HOT) 1 else page

/**
 * 热门排序下带 pid 请求，服务端会按 pid 定位而不是按页码返回；且热门响应里的 pids
 * 仍是正序首页的楼层，无法用作翻页游标，因此热门翻页不传 pid。
 */
internal fun postIdForSort(sortType: Int, postId: Long): Long =
    if (sortType == ThreadSortType.SORT_TYPE_HOT) 0 else postId

/**
 * 热门排序下不展示楼层下方的楼中楼预览：热门楼层几乎都带大量楼中楼，
 * 预览会把热评列表刷满。
 */
internal fun showSubPostPreview(sortType: Int): Boolean =
    sortType != ThreadSortType.SORT_TYPE_HOT

/** 服务端实际生效的排序（sort_type），未回或未知时按请求值处理。 */
internal fun PbPageResponseData.appliedSortType(requested: Int): Int =
    sort_type.takeIf { it in ThreadSortType.ALL_SORT_TYPES } ?: requested

/** 服务端下发的可选排序（pb_sort_info），为空时返回 null 表示沿用旧值。 */
internal fun PbPageResponseData.sortOptionsOrNull(): ImmutableList<Int>? =
    pb_sort_info.map { it.sort_type }
        .filter { it in ThreadSortType.ALL_SORT_TYPES }
        .takeIf { it.isNotEmpty() }
        ?.toImmutableList()
