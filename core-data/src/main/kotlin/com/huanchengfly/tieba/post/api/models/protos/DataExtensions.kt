package com.huanchengfly.tieba.post.api.models.protos

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableList

val List<Abstract>.abstractText: String
    get() = joinToString(separator = "") {
        when (it.type) {
            0 -> it.text.replace(Regex(" {2,}"), " ")
            4 -> it.text

            else -> ""
        }
    }

@OptIn(ExperimentalTextApi::class)
val ThreadInfo.abstractText: String
    get() = richAbstract.joinToString(separator = "") {
        when (it.type) {
            0,40 -> it.text.replace(Regex(" {2,}"), " ")
            2 -> {
                ProtoTextRuntime.registerEmoticon(it.text, it.c)
                "#(${it.c})"
            }
            else -> ""
        }
    }

val PostInfoList.abstractText: String
    get() = rich_abstract.joinToString(separator = "") {
        when (it.type) {
            0 -> it.text.replace(Regex(" {2,}"), " ")
            2 -> {
                ProtoTextRuntime.registerEmoticon(it.text, it.c)
                "#(${it.c})"
            }

            else -> ""
        }
    }

val ThreadInfo.hasAgree: Int
    get() = agree?.hasAgree ?: 0
val ThreadInfo.hasAgreed: Boolean
    get() = hasAgree == 1
val ThreadInfo.hasAbstract: Boolean
    get() = richAbstract.any { (it.type == 0 && it.text.isNotBlank()) || it.type == 2 }

fun ThreadInfo.updateAgreeStatus(
    hasAgree: Int
) = if (agree != null) {
    val currentAgree = agree!!

    if (hasAgree != currentAgree.hasAgree) {
        if (hasAgree == 1) {
            copy(
                agreeNum = agreeNum + 1,
                agree = currentAgree.copy(
                    agreeNum = currentAgree.agreeNum + 1,
                    diffAgreeNum = currentAgree.diffAgreeNum + 1,
                    hasAgree = 1
                )
            )
        } else {
            copy(
                agreeNum = agreeNum - 1,
                agree = currentAgree.copy(
                    agreeNum = currentAgree.agreeNum - 1,
                    diffAgreeNum = currentAgree.diffAgreeNum - 1,
                    hasAgree = 0
                )
            )
        }
    } else {
        this
    }
} else {
    copy(
        agreeNum = if (hasAgree == 1) agreeNum + 1 else agreeNum - 1
    )
}

fun ThreadInfo.updateCollectStatus(
    newStatus: Int,
    markPostId: Long
) = if (collectStatus != newStatus) {
    this.copy(
        collectStatus = newStatus,
        collectMarkPid = markPostId.toString()
    )
} else {
    this
}

fun Post.updateAgreeStatus(
    hasAgree: Int
) = if (agree != null) {
    val currentAgree = agree!!

    if (hasAgree != currentAgree.hasAgree) {
        if (hasAgree == 1) {
            copy(
                agree = currentAgree.copy(
                    agreeNum = currentAgree.agreeNum + 1,
                    diffAgreeNum = currentAgree.diffAgreeNum + 1,
                    hasAgree = 1
                )
            )
        } else {
            copy(
                agree = currentAgree.copy(
                    agreeNum = currentAgree.agreeNum - 1,
                    diffAgreeNum = currentAgree.diffAgreeNum - 1,
                    hasAgree = 0
                )
            )
        }
    } else {
        this
    }
} else {
    this
}

fun SubPostList.updateAgreeStatus(
    hasAgree: Int
) = if (agree != null) {
    val currentAgree = agree!!

    if (hasAgree != currentAgree.hasAgree) {
        if (hasAgree == 1) {
            copy(
                agree = currentAgree.copy(
                    agreeNum = currentAgree.agreeNum + 1,
                    diffAgreeNum = currentAgree.diffAgreeNum + 1,
                    hasAgree = 1
                )
            )
        } else {
            copy(
                agree = currentAgree.copy(
                    agreeNum = currentAgree.agreeNum - 1,
                    diffAgreeNum = currentAgree.diffAgreeNum - 1,
                    hasAgree = 0
                )
            )
        }
    } else {
        this
    }
} else {
    this
}

fun PostInfoList.updateAgreeStatus(
    hasAgree: Int,
) = if (agree != null) {
    val currentAgree = agree!!

    if (hasAgree != currentAgree.hasAgree) {
        if (hasAgree == 1) {
            copy(
                agree = currentAgree.copy(
                    agreeNum = currentAgree.agreeNum + 1,
                    diffAgreeNum = currentAgree.diffAgreeNum + 1,
                    hasAgree = 1
                ),
                agree_num = agree_num + 1
            )
        } else {
            copy(
                agree = currentAgree.copy(
                    agreeNum = currentAgree.agreeNum - 1,
                    diffAgreeNum = currentAgree.diffAgreeNum - 1,
                    hasAgree = 0
                ),
                agree_num = agree_num - 1
            )
        }
    } else {
        this
    }
} else {
    this
}

val List<PbContent>.plainText: String
    get() = ProtoTextRuntime.plainText(this)

