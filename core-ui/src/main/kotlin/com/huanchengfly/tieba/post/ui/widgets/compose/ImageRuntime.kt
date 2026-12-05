package com.huanchengfly.tieba.post.ui.widgets.compose

import android.content.Context
import com.huanchengfly.tieba.post.models.PhotoViewData

object ImageRuntime {
    var shouldLoad: (Context, Boolean) -> Boolean = { _, skipNetworkCheck -> skipNetworkCheck }
    var mediaUrl: (Context, Boolean, String, List<String?>) -> String =
        { _, isSmallPic, originUrl, smallPicUrls ->
            val urls = smallPicUrls.toList()
            if (isSmallPic) urls.firstOrNull { !it.isNullOrEmpty() } ?: originUrl else originUrl
        }
    var picId: (String?) -> String = { "" }
    var onOpenPhotoView: (Context, PhotoViewData) -> Unit = { _, _ -> }
}
