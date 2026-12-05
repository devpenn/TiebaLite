package com.huanchengfly.tieba.post.ui.page.subposts

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.bawuType
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.feature.misc.R as FeatureMiscR
import com.huanchengfly.tieba.post.HostDisplayRuntime
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import com.huanchengfly.tieba.post.ui.common.PicContentRender
import com.huanchengfly.tieba.post.ui.common.PicWaterfallContentRender
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Card
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.buildChipInlineContent
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.HostActionRuntime
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.ColorUtils.greifyColor
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.TranslationUtil
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch

@Composable
fun MiscPostAgreeBtn(
    hasAgreed: Boolean,
    agreeNum: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedColor by animateColorAsState(
        targetValue = if (hasAgreed) ExtendedTheme.colors.accent else ExtendedTheme.colors.textSecondary,
        label = "postAgreeBtnColor"
    )
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(4.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        colors = ButtonDefaults.buttonColors(
            backgroundColor = ExtendedTheme.colors.background,
            contentColor = animatedColor
        ),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (hasAgreed) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(id = FeatureMiscR.string.title_agree),
                tint = animatedColor,
                modifier = Modifier.size(16.dp)
            )
            if (agreeNum > 0) {
                Text(
                    text = agreeNum.getShortNumString(),
                    color = animatedColor,
                    style = MaterialTheme.typography.caption,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
internal fun MiscPostCard(
    postHolder: ImmutableHolder<Post>,
    contentRenders: ImmutableList<PbContentRender>,
    threadAuthorId: Long = 0L,
    blocked: Boolean = false,
    canDelete: (Post) -> Boolean = { false },
    immersiveMode: Boolean = false,
    isCollected: (Post) -> Boolean = { false },
    onUserClick: (User) -> Unit = {},
    onAgree: () -> Unit = {},
    onReplyClick: (Post) -> Unit = {},
    onMenuCopyClick: ((String) -> Unit)? = null,
    onMenuFavoriteClick: ((Post) -> Unit)? = null,
    onMenuDeleteClick: ((Post) -> Unit)? = null,
) {
    val context = LocalContext.current
    val account = LocalAccount.current
    val coroutineScope = rememberCoroutineScope()
    val post = remember(postHolder) { postHolder.get() }
    val hasPadding = remember(key1 = postHolder, key2 = immersiveMode) {
        postHolder.get { floor > 1 } && !immersiveMode
    }
    val paddingModifier = Modifier.padding(start = if (hasPadding) Sizes.Small + 8.dp else 0.dp)
    val author = postHolder.get { author!! }
    val showTitle = remember(postHolder) {
        post.title.isNotBlank() && post.floor <= 1 && post.is_ntitle != 1
    }
    val hasAgreed = remember(postHolder) { post.agree?.hasAgree == 1 }
    val agreeNum = remember(postHolder) { post.agree?.diffAgreeNum ?: 0L }
    val menuState = rememberMenuState()
    var translateResult by remember { mutableStateOf<String?>(null) }
    val translateDialogState = rememberDialogState()
    ConfirmDialog(
        dialogState = translateDialogState,
        onConfirm = {},
        title = { Text(text = stringResource(id = FeatureMiscR.string.title_translate_result)) }
    ) {
        SelectionContainer { Text(text = translateResult.orEmpty()) }
    }
    BlockableContent(
        blocked = blocked,
        blockedTip = {
            BlockTip {
                Text(
                    text = stringResource(id = FeatureMiscR.string.tip_blocked_post, postHolder.get { floor }),
                )
            }
        },
        hideBlockedContent = context.appPreferences.hideBlockedContent || immersiveMode,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 16.dp)
    ) {
        LongClickMenu(
            menuState = menuState,
            indication = null,
            onClick = { onReplyClick(post) }.takeIf { !context.appPreferences.hideReply && account != null },
            menuContent = {
                if (onMenuCopyClick != null) {
                    DropdownMenuItem(
                        onClick = {
                            val copyText =
                                if (post.floor == 1) post.title + "\n" + post.content.plainText else post.content.plainText
                            onMenuCopyClick(copyText)
                            menuState.expanded = false
                        }
                    ) { Text(text = stringResource(id = FeatureMiscR.string.menu_copy)) }
                }
                DropdownMenuItem(
                    onClick = {
                        menuState.expanded = false
                        val sourceText =
                            if (post.floor == 1) post.title + "\n" + post.content.plainText else post.content.plainText
                        coroutineScope.launch {
                            TranslationUtil.translate(
                                sourceText,
                                context.appPreferences.translationEndpoint ?: TranslationUtil.DEFAULT_ENDPOINT
                            ).onSuccess {
                                translateResult = it
                                translateDialogState.show()
                            }.onFailure {
                                context.toastShort(FeatureMiscR.string.toast_translate_fail)
                            }
                        }
                    }
                ) { Text(text = stringResource(id = FeatureMiscR.string.menu_translate)) }
                if (account != null) {
                    if (!context.appPreferences.hideReply) {
                        DropdownMenuItem(
                            onClick = {
                                onReplyClick(post)
                                menuState.expanded = false
                            }
                        ) { Text(text = stringResource(id = FeatureMiscR.string.btn_reply)) }
                    }
                    DropdownMenuItem(
                        onClick = {
                            coroutineScope.launch {
                                HostActionRuntime.reportPost(context, post.id.toString()) { }
                            }
                            menuState.expanded = false
                        }
                    ) { Text(text = stringResource(id = FeatureMiscR.string.title_report)) }
                    if (onMenuFavoriteClick != null) {
                        DropdownMenuItem(
                            onClick = {
                                onMenuFavoriteClick(post)
                                menuState.expanded = false
                            }
                        ) {
                            if (isCollected(post)) {
                                Text(text = stringResource(id = FeatureMiscR.string.title_collect_on))
                            } else {
                                Text(text = stringResource(id = FeatureMiscR.string.title_collect_floor))
                            }
                        }
                    }
                    if ((canDelete(post) || threadAuthorId == account.uid.toLong()) && onMenuDeleteClick != null) {
                        DropdownMenuItem(
                            onClick = {
                                onMenuDeleteClick(post)
                                menuState.expanded = false
                            }
                        ) { Text(text = stringResource(id = FeatureMiscR.string.title_delete)) }
                    }
                }
            }
        ) {
            Card(
                header = {
                    if (!immersiveMode) {
                        UserHeader(
                            avatar = {
                                Avatar(
                                    data = StringUtil.getAvatarUrl(author.portrait),
                                    size = Sizes.Small,
                                    contentDescription = stringResource(id = FeatureMiscR.string.user_portrait)
                                )
                            },
                            name = {
                                MiscUserNameText(
                                    userName = StringUtil.getUsernameAnnotatedString(
                                        LocalContext.current,
                                        author.name,
                                        author.nameShow
                                    ),
                                    userLevel = author.level_id,
                                    isLz = author.id == threadAuthorId,
                                    bawuType = author.bawuType,
                                )
                            },
                            desc = {
                                Text(
                                    text = getMiscPostDescText(
                                        post.time.toLong(),
                                        post.floor,
                                        author.ip_address
                                    )
                                )
                            },
                            onClick = { onUserClick(author) }
                        ) {
                            if (post.floor > 1) {
                                MiscPostAgreeBtn(hasAgreed = hasAgreed, agreeNum = agreeNum, onClick = onAgree)
                            }
                        }
                    }
                },
                content = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = paddingModifier.fillMaxWidth()
                    ) {
                        if (showTitle) {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.subtitle1,
                                fontSize = 15.sp
                            )
                        }
                        if (isCollected(post)) {
                            Chip(
                                text = stringResource(id = FeatureMiscR.string.title_collected_floor),
                                invertColor = true,
                                prefixIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                        var waterfallImages: MutableList<PicContentRender>? = null
                        contentRenders.forEach { render ->
                            if (render is PicContentRender) {
                                if (waterfallImages == null) waterfallImages = mutableListOf()
                                waterfallImages!!.add(render)
                            } else {
                                waterfallImages?.let { PicWaterfallContentRender(it) }
                                waterfallImages = null
                                render.Render()
                            }
                        }
                        waterfallImages?.let { PicWaterfallContentRender(it) }
                    }
                }
            )
        }
    }
}

@Composable
internal fun MiscUserNameText(
    userName: AnnotatedString,
    userLevel: Int,
    modifier: Modifier = Modifier,
    isLz: Boolean = false,
    bawuType: String? = null,
) {
    val text = buildAnnotatedString {
        append(userName)
        append(" ")
        if (userLevel > 0) appendInlineContent("Level", alternateText = "$userLevel")
        if (!bawuType.isNullOrBlank()) {
            append(" ")
            appendInlineContent("Bawu", alternateText = bawuType)
        }
        if (isLz) {
            append(" ")
            appendInlineContent("Lz")
        }
    }
    Text(
        text = text,
        inlineContent = mapOf(
            "Level" to buildChipInlineContent(
                "18",
                color = Color(getMiscIconColorByLevel("$userLevel")),
                backgroundColor = Color(getMiscIconColorByLevel("$userLevel")).copy(alpha = 0.25f)
            ),
            "Bawu" to buildChipInlineContent(
                bawuType ?: "",
                color = ExtendedTheme.colors.primary,
                backgroundColor = ExtendedTheme.colors.primary.copy(alpha = 0.1f)
            ),
            "Lz" to buildChipInlineContent(stringResource(id = FeatureMiscR.string.tip_lz)),
        ),
        modifier = modifier
    )
}

private fun getMiscPostDescText(time: Long, floor: Int, ipAddress: String?): String {
    val texts = listOfNotNull(
        DateTimeUtils.getRelativeTimeString(HostDisplayRuntime.context(), time),
        if (floor > 1) HostDisplayRuntime.context().getString(FeatureMiscR.string.tip_post_floor, floor) else null,
        ipAddress?.takeIf { it.isNotEmpty() }?.let {
            HostDisplayRuntime.context().getString(FeatureMiscR.string.text_ip_location, it)
        }
    )
    return texts.joinToString(" · ")
}

private fun getMiscIconColorByLevel(level: String?): Int {
    var color = 0xFFB7BCB6.toInt()
    when (level) {
        "1", "2", "3" -> color = 0xFF2FBEAB.toInt()
        "4", "5", "6", "7", "8", "9" -> color = 0xFF3AA7E9.toInt()
        "10", "11", "12", "13", "14", "15" -> color = 0xFFFFA126.toInt()
        "16", "17", "18" -> color = 0xFFFF9C19.toInt()
    }
    return greifyColor(color, 0.2f)
}
