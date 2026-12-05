package com.huanchengfly.tieba.post.initializer

import android.app.Application
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.CrashUtil
import com.huanchengfly.tieba.post.utils.EmoticonManager
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking

/** 非阻塞启动尾巴：崩溃取证、屏蔽库与表情库初始化。 */
fun Application.startBackgroundInitialization() {
    thread {
        // 导出上次崩溃留档到 Download/TiebaLiteCrash（取证用，无日志则跳过）
        runCatching { CrashUtil.exportLastCrash(this) }
        runBlocking { BlockManager.init() }
        EmoticonManager.init(this)
    }
}
