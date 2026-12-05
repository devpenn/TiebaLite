package com.huanchengfly.tieba.post

import android.content.Context
import com.huanchengfly.tieba.post.initializer.bindCoreRuntime
import com.huanchengfly.tieba.post.initializer.bindFeatureRuntime

/** Runtime 绑定入口；两段调用顺序必须与历史单函数完全一致。 */
fun Context.bindAppRuntime() {
    bindCoreRuntime()
    bindFeatureRuntime()
}
