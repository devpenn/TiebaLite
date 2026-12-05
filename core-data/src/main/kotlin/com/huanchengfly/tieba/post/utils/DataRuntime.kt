package com.huanchengfly.tieba.post.utils

import android.content.Context

object DataRuntime {
    @Volatile
    private var hostContext: Context? = null

    fun init(context: Context) {
        hostContext = context.applicationContext
    }

    fun requireContext(): Context =
        checkNotNull(hostContext) { "DataRuntime is not initialized" }
}
