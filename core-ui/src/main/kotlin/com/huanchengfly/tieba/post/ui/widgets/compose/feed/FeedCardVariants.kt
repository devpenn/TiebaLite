package com.huanchengfly.tieba.post.ui.widgets.compose.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.api.models.ThreadBean
import com.huanchengfly.tieba.post.api.models.protos.OriginThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.PostInfoList
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.abstractText
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable

@Composable
internal fun FeedCardFromThreadInfo(
    item: ImmutableHolder<ThreadInfo>,
    onClick: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    modifier: Modifier = Modifier,
    onClickReply: (ThreadInfo) -> Unit = {},
    onClickUser: (User) -> Unit = {},
    onClickForum: (SimpleForum) -> Unit = {},
    onClickOriginThread: (OriginThreadInfo) -> Unit = {},
    dislikeAction: @Composable () -> Unit = {},
) {
    FeedCardContainer(
        header = {
            val author = remember(item) { item.getNullableImmutable { author } }
            author?.let {
                ThreadUserHeader(
                    userProvider = { it },
                    timeProvider = { item.get { lastTimeInt } },
                    onClick = {
                        onClickUser(it.get())
                    },
                ) { dislikeAction() }
            }
        },
        content = {
            FeedThreadContent(
                title = item.get { title },
                abstractText = item.get { abstractText },
                tabName = item.get { tabName },
                showTitle = item.get { isNoTitle != 1 && title.isNotBlank() },
                showAbstract = item.get { abstractText.isNotBlank() },
                isGood = item.get { isGood == 1 },
            )

            FeedThreadMedia(
                item = item,
            )

            item.getNullableImmutable { origin_thread_info }
                .takeIf { item.get { is_share_thread } == 1 }?.let {
                    FeedOriginThreadCard(
                        originThreadInfo = it,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ExtendedTheme.colors.floorCard)
                            .debounceClickable(onClick = {
                                onClickOriginThread(it.get())
                            })
                            .padding(16.dp)
                    )
                }

            FeedThreadForumInfo(item = item, onClick = onClickForum)
        },
        action = {
            Row(modifier = Modifier.fillMaxWidth()) {
                FeedThreadShareBtn(
                    shareNum = item.get { shareNum }.toString(),
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )

                FeedThreadReplyBtn(
                    replyNum = item.get { replyNum }.toString(),
                    onClick = { onClickReply(item.get()) },
                    modifier = Modifier.weight(1f)
                )

                FeedThreadAgreeBtn(
                    hasAgree = item.get { agree?.hasAgree == 1 },
                    agreeNum = item.get { agreeNum }.toString(),
                    onClick = { onAgree(item.get()) },
                    modifier = Modifier.weight(1f)
                )
            }
        },
        onClick = { onClick(item.get()) },
        modifier = modifier,
    )
}


@Composable
internal fun FeedCardFromThreadBean(
    item: ImmutableHolder<ThreadBean>,
    onClick: (ThreadBean) -> Unit,
    onAgree: (ThreadBean) -> Unit,
    modifier: Modifier = Modifier,
    onClickReply: (ThreadBean) -> Unit = {},
    onClickUser: (id: Long) -> Unit = {},
    onClickForum: (name: String) -> Unit = {},
    onClickOriginThread: (OriginThreadInfo) -> Unit = {},
) {
    FeedCardContainer(
        header = {
            FeedUserHeader(
                nameProvider = { item.get { threadInfo.author.name }.orEmpty() },
                nameShowProvider = { item.get { threadInfo.author.showNickName } },
                portraitProvider = { item.get { threadInfo.author.portrait } },
                timeProvider = { item.get { threadInfo.createTime.toInt() } },
                onClick = {
                    onClickUser(item.get { threadInfo.userId })
                },
            )
        },
        content = {
            FeedThreadContent(
                title = item.get { threadInfo.title!! },
                abstractText = item.get { threadInfo.abstractText },
                showTitle = item.get { threadInfo.title?.isNotBlank() == true },
                showAbstract = item.get { threadInfo.abstractText.isNotBlank() },
            )

            FeedThreadMedia(
                forumId = item.get { threadInfo.forumId },
                forumName = item.get { threadInfo.forumName },
                threadId = item.get { threadInfo.threadId },
            )
            FeedThreadForumInfo(
                forumName = item.get { threadInfo.forumName },
                forumAvatar = item.get { threadInfo.avatar },
                onClick = { onClickForum(item.get { threadInfo.forumName }) }
            )
        },
        action = {
            Row(modifier = Modifier.fillMaxWidth()) {
                FeedThreadShareBtn(
                    shareNum = item.get { threadInfo.shareNum }.toString(),
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )

                FeedThreadReplyBtn(
                    replyNum = item.get { threadInfo.replyNum }.toString(),
                    onClick = { onClickReply(item.get()) },
                    modifier = Modifier.weight(1f)
                )

                FeedThreadAgreeBtn(
                    hasAgree = item.get { threadInfo.agree.hasAgree == 1 },
                    agreeNum = item.get { threadInfo.agreeNum }.toString(),
                    onClick = { onAgree(item.get()) },
                    modifier = Modifier.weight(1f)
                )
            }
        },
        onClick = { onClick(item.get()) },
        modifier = modifier,
    )
}

@Composable
internal fun FeedCardFromPostInfoList(
    item: ImmutableHolder<PostInfoList>,
    onClick: (PostInfoList) -> Unit,
    onAgree: (PostInfoList) -> Unit,
    modifier: Modifier = Modifier,
    onClickReply: (PostInfoList) -> Unit = {},
    onClickUser: (id: Long) -> Unit = {},
    onClickForum: (name: String) -> Unit = {},
    onClickOriginThread: (OriginThreadInfo) -> Unit = {},
) {
    FeedCardContainer(
        header = {
            FeedUserHeader(
                nameProvider = { item.get { user_name } },
                nameShowProvider = { item.get { name_show } },
                portraitProvider = { item.get { user_portrait } },
                timeProvider = { item.get { create_time } },
                onClick = {
                    onClickUser(item.get { user_id })
                },
            )
        },
        content = {
            FeedThreadContent(
                title = item.get { title },
                abstractText = item.get { abstractText },
                showTitle = item.get { is_ntitle != 1 && title.isNotBlank() },
                showAbstract = item.get { abstractText.isNotBlank() },
            )

            FeedThreadMedia(
                forumId = item.get { forum_id },
                forumName = item.get { forum_name },
                threadId = item.get { thread_id },
                medias = item.getImmutableList { media },
                videoInfo = item.getNullableImmutable { video_info }
            )

            item.getNullableImmutable { origin_thread_info }
                .takeIf { item.get { is_share_thread } == 1 }?.let {
                    FeedOriginThreadCard(
                        originThreadInfo = it,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ExtendedTheme.colors.floorCard)
                            .debounceClickable(onClick = {
                                onClickOriginThread(it.get())
                            })
                            .padding(16.dp)
                    )
                }

            FeedThreadForumInfo(
                forumName = item.get { forum_name },
                forumAvatar = null,
                onClick = { onClickForum(item.get { forum_name }) }
            )
        },
        action = {
            Row(modifier = Modifier.fillMaxWidth()) {
                FeedThreadShareBtn(
                    shareNum = item.get { share_num }.toString(),
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )

                FeedThreadReplyBtn(
                    replyNum = item.get { reply_num }.toString(),
                    onClick = { onClickReply(item.get()) },
                    modifier = Modifier.weight(1f)
                )

                FeedThreadAgreeBtn(
                    hasAgree = item.get { agree?.hasAgree == 1 },
                    agreeNum = item.get { agree_num }.toString(),
                    onClick = { onAgree(item.get()) },
                    modifier = Modifier.weight(1f)
                )
            }
        },
        onClick = { onClick(item.get()) },
        modifier = modifier,
    )
}

