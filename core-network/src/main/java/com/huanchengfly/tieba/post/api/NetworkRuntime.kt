package com.huanchengfly.tieba.post.api

import com.huanchengfly.tieba.post.utils.DataRuntime

object NetworkRuntime {
    var userAgentProvider: () -> String? = { null }
    var screenHeightProvider: () -> Int = { DataRuntime.requireContext().resources.displayMetrics.heightPixels }
    var screenWidthProvider: () -> Int = { DataRuntime.requireContext().resources.displayMetrics.widthPixels }
    var unknownErrorMessage: String = "未知错误"
    var connectivityTimeoutMessage: String = "连接超时"
    var noInternetMessage: String = "无网络连接"
    var isNetworkConnected: () -> Boolean = { true }
    var baiduIdProvider: () -> String? = { null }
    var saveBaiduId: suspend (String) -> Unit = {}
    var md5: (String) -> String = { it }
}
