package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.runtime.getValue
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlignVerticalTop
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.feature.thread.R as FeatureThreadR
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import kotlinx.collections.immutable.ImmutableList
import kotlin.concurrent.thread
import kotlin.math.max

internal fun LazyListScope.threadLoadPreviousItem(
    hasPrevious: Boolean,
    threadId: Long,
    currentPageMax: Int,
    forumId: Long?,
    data: ImmutableList<PostItemData>,
    isSeeLz: Boolean,
    sortType: Int,
    viewModel: ThreadViewModel,
) {
    item(key = "LoadPreviousBtn") {
        if (hasPrevious) {
            Container {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .debounceClickable(onClick = {
                            viewModel.send(
                                ThreadUiIntent.LoadPrevious(
                                    threadId,
                                    max(currentPageMax - 1, 1),
                                    forumId,
                                    postId = data
                                        .first()
                                        .post
                                        .get { id },
                                    seeLz = isSeeLz,
                                    sortType = sortType,
                                    postIds = data.map { it.post.get { id } }
                                )
                            )
                        })
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AlignVerticalTop,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = stringResource(id = FeatureThreadR.string.btn_load_previous),
                        color = ExtendedTheme.colors.text,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

internal fun LazyListScope.threadEmptyTipItem(
    canReload: Boolean,
    onReload: () -> Unit,
) {
    item(key = "EmptyTip") {
        Container {
            TipScreen(
                title = { Text(text = stringResource(id = CoreUiR.string.title_empty)) },
                image = {
                    val composition by rememberLottieComposition(
                        LottieCompositionSpec.RawRes(CoreUiR.raw.lottie_empty_box)
                    )
                    LottieAnimation(
                        composition = composition,
                        iterations = LottieConstants.IterateForever,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f)
                    )
                },
                actions = {
                    if (canReload) {
                        Button(onClick = onReload) {
                            Text(text = stringResource(id = CoreUiR.string.btn_refresh))
                        }
                    }
                },
                modifier = Modifier.fillParentMaxSize(),
                scrollable = false
            )
        }
    }
}

internal fun LazyListScope.threadSeeLzEmptyTipItem(
    onSeeAllReplies: () -> Unit,
) {
    item(key = "SeeLzEmptyTip") {
        Container {
            TipScreen(
                title = { Text(text = stringResource(id = FeatureThreadR.string.tip_see_lz_empty)) },
                image = {
                    val composition by rememberLottieComposition(
                        LottieCompositionSpec.RawRes(CoreUiR.raw.lottie_empty_box)
                    )
                    LottieAnimation(
                        composition = composition,
                        iterations = LottieConstants.IterateForever,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f)
                    )
                },
                actions = {
                    Button(onClick = onSeeAllReplies) {
                        Text(text = stringResource(id = FeatureThreadR.string.btn_see_all_replies))
                    }
                },
                modifier = Modifier.fillParentMaxSize(),
                scrollable = false
            )
        }
    }
}
