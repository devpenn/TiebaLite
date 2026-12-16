package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.feature.thread.R as FeatureThreadR
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.HorizontalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import kotlin.concurrent.thread

internal fun LazyListScope.threadHeaderItem(
    thread: ImmutableHolder<ThreadInfo>?,
    isSeeLz: Boolean,
    curSortType: Int,
    sortOptions: List<Int>,
    forumId: Long?,
    threadId: Long,
    viewModel: ThreadViewModel,
) {
    stickyHeader(key = "ThreadHeader") {
        Container {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colors.background)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
//                                            Text(
//                                                text = stringResource(
//                                                    FeatureThreadR.string.title_thread_header,
//                                                    "${thread?.get { replyNum - 1 } ?: 0}"),
//                                                fontSize = 13.sp,
//                                                fontWeight = FontWeight.Bold,
//                                                color = ExtendedTheme.colors.text,
//                                                modifier = Modifier.padding(horizontal = 8.dp),
//                                            )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(IntrinsicSize.Min)
                ) {
                    Text(
                        text = stringResource(
                            FeatureThreadR.string.title_thread_header,
                            "${thread?.get { replyNum - 1 } ?: 0}"),
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .debounceClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = isSeeLz,
                                onClick = {
                                    if (isSeeLz) {
                                        viewModel.send(
                                            ThreadUiIntent.LoadFirstPage(
                                                threadId = threadId,
                                                forumId = forumId,
                                                seeLz = false,
                                                sortType = curSortType
                                            )
                                        )
                                    }
                                }),
                        fontSize = 13.sp,
                        fontWeight = if (!isSeeLz) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (!isSeeLz) ExtendedTheme.colors.text else ExtendedTheme.colors.textSecondary,
                    )
                    HorizontalDivider()
                    Text(
                        text = stringResource(FeatureThreadR.string.title_see_lz),
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .debounceClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                enabled = !isSeeLz,
                                indication = null,
                                onClick =
                                    {
                                        if (!isSeeLz) {
                                            viewModel.send(
                                                ThreadUiIntent.LoadFirstPage(
                                                    threadId = threadId,
                                                    forumId = forumId,
                                                    seeLz = true,
                                                    sortType = curSortType
                                                )
                                            )
                                        }
                                    }),
                        fontSize = 13.sp,
                        fontWeight = if (isSeeLz) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSeeLz) ExtendedTheme.colors.text else ExtendedTheme.colors.textSecondary,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                ThreadSortToggle(
                    sortType = curSortType,
                    sortOptions = sortOptions,
                    onSelect = {
                        viewModel.send(
                            ThreadUiIntent.LoadFirstPage(
                                threadId = threadId,
                                forumId = forumId,
                                seeLz = isSeeLz,
                                sortType = it
                            )
                        )
                    },
                )
            }
        }
    }
}

/**
 * 回复排序切换，档位来自服务端（pb_sort_info）：选中项加粗高亮，中间细分隔线。
 */
@Composable
internal fun ThreadSortToggle(
    sortType: Int,
    sortOptions: List<Int>,
    onSelect: (Int) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(IntrinsicSize.Min)
    ) {
        sortOptions.forEachIndexed { index, option ->
            if (index > 0) {
                HorizontalDivider()
            }
            val selected = option == sortType
            Text(
                text = threadSortTypeName(option),
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .debounceClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        enabled = !selected,
                        indication = null,
                        onClick = { if (!selected) onSelect(option) },
                    ),
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) ExtendedTheme.colors.text else ExtendedTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
internal fun threadSortTypeName(sortType: Int): String = stringResource(
    when (sortType) {
        ThreadSortType.SORT_TYPE_HOT -> FeatureThreadR.string.title_sort_hot
        ThreadSortType.SORT_TYPE_DESC -> FeatureThreadR.string.title_desc
        else -> FeatureThreadR.string.title_asc
    }
)
