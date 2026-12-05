package com.huanchengfly.tieba.post

import android.content.Context

object HostDisplayRuntime {
    var density: Float = 1f
    var screenWidth: Int = 0
    var screenHeight: Int = 0
    var contextProvider: () -> Context = { error("HostDisplayRuntime.contextProvider is not bound") }
    fun context(): Context = contextProvider()
}
