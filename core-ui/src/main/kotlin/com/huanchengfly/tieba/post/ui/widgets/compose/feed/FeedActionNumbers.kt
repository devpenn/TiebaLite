package com.huanchengfly.tieba.post.ui.widgets.compose.feed

import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString

/**
 * Normalizes a feed action count before localized “no count” text is selected.
 *
 * `null` means the caller should fall back to its localized empty label; non-null is already short-number formatted.
 */
internal fun feedActionButtonCount(rawCount: String): String? {
    return if (rawCount == "0" || rawCount.isEmpty()) {
        null
    } else {
        rawCount.toLongOrNull()?.getShortNumString() ?: rawCount
    }
}
