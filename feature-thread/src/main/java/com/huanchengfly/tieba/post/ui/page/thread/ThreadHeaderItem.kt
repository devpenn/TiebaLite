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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(IntrinsicSize.Min)
                ) {
                    Text(
                        text = stringResource(FeatureThreadR.string.title_asc),
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .debounceClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                enabled = (curSortType == 1),
                                indication = null,
                                onClick =
                                    {
                                        if (curSortType == 1) {
                                            viewModel.send(
                                                ThreadUiIntent.LoadFirstPage(
                                                    threadId = threadId,
                                                    forumId = forumId,
                                                    seeLz = isSeeLz,
                                                    sortType = 0
                                                )
                                            )
                                        }
                                    }),
                        fontSize = 13.sp,
                        fontWeight = if (curSortType == 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (curSortType == 0) ExtendedTheme.colors.text else ExtendedTheme.colors.textSecondary,
                    )
                    HorizontalDivider()
                    Text(
                        text = stringResource(FeatureThreadR.string.title_desc),
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .debounceClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                enabled = (curSortType == 0),
                                indication = null,
                                onClick =
                                    {
                                        if (curSortType == 0) {
                                            viewModel.send(
                                                ThreadUiIntent.LoadFirstPage(
                                                    threadId = threadId,
                                                    forumId = forumId,
                                                    seeLz = isSeeLz,
                                                    sortType = 1
                                                )
                                            )
                                        }
                                    }),
                        fontSize = 13.sp,
                        fontWeight = if (curSortType == 1) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (curSortType == 1) ExtendedTheme.colors.text else ExtendedTheme.colors.textSecondary,
                    )
                }
            }
        }
    }
}
