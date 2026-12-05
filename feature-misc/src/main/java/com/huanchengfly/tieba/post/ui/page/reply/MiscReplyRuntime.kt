package com.huanchengfly.tieba.post.ui.page.reply

import com.huanchengfly.tieba.post.api.models.UploadPictureResultBean
import kotlinx.coroutines.flow.Flow

/** Host upload boundary for Reply; App binds the legacy uploader. */
object MiscReplyRuntime {
    /**
     * 待总控绑定：App 侧接 ImageUploader(forumName).uploadImages。
     */
    var uploadImages: (
        forumName: String,
        filePaths: List<String>,
        isOriginImage: Boolean,
    ) -> Flow<List<UploadPictureResultBean>> = { _, _, _ ->
        throw IllegalStateException("MiscReplyRuntime.uploadImages is not bound")
    }
}
