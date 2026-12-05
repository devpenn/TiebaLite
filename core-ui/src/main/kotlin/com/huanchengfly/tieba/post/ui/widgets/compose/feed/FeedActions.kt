package com.huanchengfly.tieba.post.ui.widgets.compose.feed

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ProvideTextStyle
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideContentColor
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString

@Composable
internal fun FeedActionBtn(
    icon: @Composable () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    onClick: (() -> Unit)? = null,
) {
    val clickableModifier =
        if (onClick != null) Modifier.debounceClickable(onClick = onClick) else Modifier
    Row(
        modifier = clickableModifier
            .padding(vertical = 16.dp)
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        ProvideContentColor(color = color) {
            Box(modifier = Modifier.size(18.dp)) {
                icon()
            }
            Spacer(modifier = Modifier.width(8.dp))
            ProvideTextStyle(value = MaterialTheme.typography.caption) {
                text()
            }
        }
    }
}

@Composable
internal fun FeedThreadReplyBtn(
    replyNum: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FeedActionBtn(
        icon = {
            Icon(
                imageVector = ImageVector.vectorResource(id = CoreUiR.drawable.ic_comment_new),
                contentDescription = stringResource(id = CoreUiR.string.desc_comment),
            )
        },
        text = {
            Text(
                text = if (replyNum == "0" || replyNum.isEmpty())
                    stringResource(id = CoreUiR.string.title_reply)
                else replyNum.toLongOrNull()?.getShortNumString() ?: replyNum
            )
        },
        modifier = modifier,
        onClick = onClick,
        color = ExtendedTheme.colors.textSecondary,
    )
}

@Composable
internal fun FeedThreadAgreeBtn(
    hasAgree: Boolean,
    agreeNum: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor =
        if (hasAgree) ExtendedTheme.colors.primary else ExtendedTheme.colors.textSecondary
    val animatedColor by animateColorAsState(contentColor, label = "agreeBtnContentColor")

    FeedActionBtn(
        icon = {
            Icon(
                imageVector = if (hasAgree) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(id = CoreUiR.string.desc_like),
            )
        },
        text = {
            Text(
                text = if (agreeNum == "0" || agreeNum.isEmpty())
                    stringResource(id = CoreUiR.string.title_agree)
                else agreeNum.toLongOrNull()?.getShortNumString() ?: agreeNum
            )
        },
        modifier = modifier,
        color = animatedColor,
        onClick = onClick
    )
}

@Composable
internal fun FeedThreadShareBtn(
    shareNum: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FeedActionBtn(
        icon = {
            Icon(
                imageVector = Icons.Rounded.SwapCalls,
                contentDescription = stringResource(id = CoreUiR.string.desc_share),
            )
        },
        text = {
            Text(
                text = if (shareNum == "0" || shareNum.isEmpty())
                    stringResource(id = CoreUiR.string.title_share)
                else shareNum.toLongOrNull()?.getShortNumString() ?: shareNum
            )
        },
        modifier = modifier,
        onClick = onClick,
        color = ExtendedTheme.colors.textSecondary,
    )
}
