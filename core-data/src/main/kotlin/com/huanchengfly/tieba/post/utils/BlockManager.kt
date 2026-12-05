package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.api.models.MessageListBean
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.abstractText
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.Block.Companion.getKeywords
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.regex.Pattern

object BlockManager {
    private val blockList: MutableList<Block> = mutableListOf()

    // 按类别维护的不可变快照：shouldBlock 每条内容都会调用，
    // 直接引用快照避免每次 getter 都 filter/Gson 反序列化分配新列表
    @Volatile
    var blackList: List<Block> = emptyList()
        private set

    @Volatile
    var whiteList: List<Block> = emptyList()
        private set

    // 关键词匹配预处理：精确词 + 已编译正则（非法正则在构建时被丢弃）
    @Volatile
    private var blackKeywordMatch = KeywordMatch(emptyList(), emptyList())

    @Volatile
    private var whiteKeywordMatch = KeywordMatch(emptyList(), emptyList())

    private class KeywordMatch(
        val exact: List<String>,
        val regexes: List<Pattern>,
    ) {
        fun matches(content: String): Boolean =
            exact.any { content.contains(it) } || regexes.any { it.matcher(content).find() }
    }

    /** 词库或列表变化后重建快照（低频：仅增删屏蔽规则、初始化时触发） */
    private fun refreshGroups() {
        synchronized(blockList) {
            blackList = blockList.filter { it.category == Block.CATEGORY_BLACK_LIST }
            whiteList = blockList.filter { it.category == Block.CATEGORY_WHITE_LIST }
            blackKeywordMatch = buildKeywordMatch(blackList)
            whiteKeywordMatch = buildKeywordMatch(whiteList)
        }
    }

    private fun buildKeywordMatch(blocks: List<Block>): KeywordMatch {
        val exact = mutableListOf<String>()
        val regexes = mutableListOf<Pattern>()
        blocks.filter { it.type == Block.TYPE_KEYWORD }.forEach { block ->
            if (block.isRegex) {
                block.getKeywords().forEach { keyword ->
                    runCatching { Pattern.compile(keyword) }
                        .onSuccess { regexes += it }
                }
            } else {
                exact += block.getKeywords()
            }
        }
        return KeywordMatch(exact, regexes)
    }

    suspend fun addBlock(block: Block): Block {
        val id = DatabaseUtil.insertBlock(block)
        val savedBlock = block.copy(id = id)
        synchronized(blockList) { blockList.add(savedBlock) }
        refreshGroups()
        return savedBlock
    }

    fun addBlockAsync(
        block: Block,
        callback: ((Boolean) -> Unit)? = null,
    ) {
        AppScope.launch {
            val id = DatabaseUtil.insertBlock(block)
            val savedBlock = block.copy(id = id)
            synchronized(blockList) { blockList.add(savedBlock) }
            refreshGroups()
            callback?.invoke(true)
        }
    }

    suspend fun removeBlock(id: Long) {
        DatabaseUtil.deleteBlockById(id)
        synchronized(blockList) { blockList.removeAll { it.id == id } }
        refreshGroups()
    }

    suspend fun init() {
        val blocks = DatabaseUtil.getAllBlocks()
        synchronized(blockList) { blockList.addAll(blocks) }
        refreshGroups()
    }

    fun shouldBlock(content: String): Boolean {
        if (whiteKeywordMatch.matches(content)) return false
        return blackKeywordMatch.matches(content)
    }

    fun shouldBlock(userId: Long = 0L, userName: String? = null): Boolean {
        val isWhite = whiteList.any { block ->
            !block.isRegex &&
                    block.type == Block.TYPE_USER &&
                    (block.uid == userId.toString() || block.username == userName)
        }
        if (isWhite) return false

        val isBlack = blackList.any { block ->
            !block.isRegex &&
                    block.type == Block.TYPE_USER &&
                    (block.uid == userId.toString() || block.username == userName)
        }
        return isBlack
    }

    fun shouldBlockForum(forumName: String?): Boolean {
        if (forumName.isNullOrEmpty()) return false
        val isWhite = whiteList.any { block ->
            block.type == Block.TYPE_FORUM && block.getKeywords().any { it == forumName }
        }
        if (isWhite) return false
        return blackList.any { block ->
            block.type == Block.TYPE_FORUM && block.getKeywords().any { it == forumName }
        }
    }

    fun ThreadInfo.shouldBlock(): Boolean =
        shouldBlockForum(forumName) ||
                shouldBlock(title) || shouldBlock(abstractText) || shouldBlock(
            authorId.takeIf { it != 0L } ?: (author?.id ?: -1),
            author?.let { currentAuthor -> currentAuthor.name.ifEmpty { currentAuthor.nameShow } })

    fun Post.shouldBlock(): Boolean =
        shouldBlock(content.plainText) || shouldBlock(
            author_id.takeIf { it != 0L } ?: (author?.id ?: -1),
            author?.let { currentAuthor -> currentAuthor.name.ifEmpty { currentAuthor.nameShow } })

    fun SubPostList.shouldBlock(): Boolean =
        shouldBlock(content.plainText) || shouldBlock(
            author_id.takeIf { it != 0L } ?: (author?.id ?: -1),
            author?.let { currentAuthor -> currentAuthor.name.ifEmpty { currentAuthor.nameShow } })

    fun MessageListBean.MessageInfoBean.shouldBlock(): Boolean {
        val replyer = replyer
        return shouldBlock(content.orEmpty()) || shouldBlock(
            replyer?.id?.toLongOrNull() ?: -1,
            replyer?.name?.ifEmpty { replyer.nameShow }
        )
    }
}
