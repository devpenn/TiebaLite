package com.huanchengfly.tieba.post.utils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * 应用级协程作用域：与进程同生命周期，SupervisorJob 保证单个任务失败不取消兄弟任务。
 * 仅用于无宿主的后台任务，有明确生命周期归属的场景应使用对应作用域。
 */
val AppScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
