package com.huanchengfly.tieba.post.api


object NetworkRuntime {
    var userAgentProvider: () -> String? = { null }
    var screenHeightProvider: () -> Int = { 0 }
    var screenWidthProvider: () -> Int = { 0 }
    var unknownErrorMessage: String = "未知错误"
    var connectivityTimeoutMessage: String = "连接超时"
    var noInternetMessage: String = "无网络连接"
    var isNetworkConnected: () -> Boolean = { true }
    var baiduIdProvider: () -> String? = { null }
    var saveBaiduId: suspend (String) -> Unit = {}
    var md5: (String) -> String = { it }
}
