package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils

/**
 * 帖子上下文昵称统一样式（全场景唯一调整点）。
 *
 * 覆盖范围：
 * - 帖子页楼层名行（UserNameText）
 * - 楼中楼弹层楼层主体 / 列表项名行
 * - 帖子页楼中楼预览内联名（getContentText）
 * - 「回复 人名:」被回复人名
 *
 * 规范：辅助灰（textSecondary）+ 常规字重；未来调整只改本文件。
 */
@Composable
fun PostNicknameSpanStyle(fontWeight: FontWeight = FontWeight.Normal): SpanStyle =
    SpanStyle(color = ExtendedTheme.colors.textSecondary, fontWeight = fontWeight)

/** 非 Compose 上下文（ViewModel / protobuf 扩展）取昵称灰色。 */
fun postNicknameColor(context: android.content.Context): Color =
    Color(ThemeUtils.getColorByAttr(context, CoreUiR.attr.colorTextSecondary))

/** Text 形态昵称（名行），可选点击跳转资料页。 */
@Composable
fun PostNicknameText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    onClick: (() -> Unit)? = null,
) {
    Text(
        text = text,
        maxLines = maxLines,
        overflow = overflow,
        style = MaterialTheme.typography.body2.copy(
            color = ExtendedTheme.colors.textSecondary,
            fontWeight = FontWeight.Normal,
        ),
        modifier = modifier.then(
            if (onClick != null) Modifier.debounceClickable(onClick = onClick) else Modifier
        ),
    )
}
