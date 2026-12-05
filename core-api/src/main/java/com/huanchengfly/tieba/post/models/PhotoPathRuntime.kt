package com.huanchengfly.tieba.post.models

import android.content.Context
import android.net.Uri

object PhotoPathRuntime {
    @JvmStatic
    fun resolve(context: Context, uri: Uri?): String = realPathFromUri(context, uri)

    var realPathFromUri: (Context, Uri?) -> String = { _, _ -> "" }
}
