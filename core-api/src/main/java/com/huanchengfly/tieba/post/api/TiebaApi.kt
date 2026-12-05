package com.huanchengfly.tieba.post.api

import com.huanchengfly.tieba.post.api.interfaces.ITiebaApi

/**
 * 跨 feature 稳定 API 入口。
 * 宿主在 Hilt 装配时同步绑定同一 singleton，保证 `TiebaApi.getInstance()` 与注入行为一致。
 */
object TiebaApi {
    private lateinit var delegate: ITiebaApi

    fun bind(instance: ITiebaApi) {
        delegate = instance
    }

    fun getInstance(): ITiebaApi = delegate
}
