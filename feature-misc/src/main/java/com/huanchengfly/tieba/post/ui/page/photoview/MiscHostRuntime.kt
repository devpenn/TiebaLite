package com.huanchengfly.tieba.post.ui.page.photoview

import android.content.Context
import android.net.Uri

/** Host-only capabilities used by migrated misc activities. */
object MiscHostRuntime {
    var statusBarFontDark: () -> Boolean = { false }
    var navigationBarFontDark: () -> Boolean = { false }

    /**
     * Host downloads an image to public media storage. [forShare] keeps the legacy
     * share-cache semantics; [onUri] receives a readable content/file URI.
     * 待总控绑定：App 侧接 ImageUtil.download。
     */
    var downloadImage: (
        context: Context,
        url: String?,
        forShare: Boolean,
        onUri: (Uri) -> Unit,
    ) -> Unit = { _, _, _, _ -> }

    fun download(
        context: Context,
        url: String?,
        forShare: Boolean = false,
        onUri: (Uri) -> Unit = {},
    ) = downloadImage(context, url, forShare, onUri)
}
