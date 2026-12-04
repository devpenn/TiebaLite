package com.huanchengfly.tieba.post.ui.page.settings.block.blocklist

import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.PartialChange
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiEvent
import com.huanchengfly.tieba.post.arch.UiIntent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.toJson
import com.huanchengfly.tieba.post.ui.page.settings.SettingsBlockRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

@HiltViewModel
class BlockListViewModel @Inject constructor(
    private val blockRepository: SettingsBlockRepository
) :
    BaseViewModel<BlockListUiIntent, BlockListPartialChange, BlockListUiState, BlockListUiEvent>() {
    override fun createInitialState(): BlockListUiState = BlockListUiState()

    override fun createPartialChangeProducer(): PartialChangeProducer<BlockListUiIntent, BlockListPartialChange, BlockListUiState> =
        BlockSettingsPartialChangeProducer(blockRepository)

    override fun dispatchEvent(partialChange: BlockListPartialChange): UiEvent? =
        when (partialChange) {
            is BlockListPartialChange.Load.Failure -> BlockListUiEvent.Toast(partialChange.error.message ?: "未知错误")
            is BlockListPartialChange.Add.Failure -> BlockListUiEvent.Toast(partialChange.error.message ?: "未知错误")
            is BlockListPartialChange.Delete.Failure -> BlockListUiEvent.Toast(partialChange.error.message ?: "未知错误")
            is BlockListPartialChange.Add.Success -> BlockListUiEvent.Success.Add
            is BlockListPartialChange.Delete.Success -> BlockListUiEvent.Success.Delete
            else -> null
        }

    private class BlockSettingsPartialChangeProducer(
        private val blockRepository: SettingsBlockRepository
    ) :
        PartialChangeProducer<BlockListUiIntent, BlockListPartialChange, BlockListUiState> {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun toPartialChangeFlow(intentFlow: Flow<BlockListUiIntent>): Flow<BlockListPartialChange> =
            merge(
                intentFlow.filterIsInstance<BlockListUiIntent.Load>()
                    .flatMapConcat { produceLoadPartialChange() },
                intentFlow.filterIsInstance<BlockListUiIntent.Add>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<BlockListUiIntent.Delete>()
                    .flatMapConcat { it.producePartialChange() },
            )

        private fun produceLoadPartialChange(): Flow<BlockListPartialChange.Load> =
            flowOf<BlockListPartialChange.Load>(
                BlockListPartialChange.Load.Success(
                    blockRepository.blackList,
                    blockRepository.whiteList
                )
            )
                .onStart { BlockListPartialChange.Load.Start }
                .catch { emit(BlockListPartialChange.Load.Failure(it)) }

        private fun BlockListUiIntent.Add.producePartialChange(): Flow<BlockListPartialChange.Add> =
            flow<BlockListPartialChange.Add> {
                val block = Block(
                    category = category,
                    type = type,
                    keywords = keywords.toJson(),
                    isRegex = if (type == Block.TYPE_FORUM) false else isRegex
                )
                val savedBlock = blockRepository.addBlock(block)
                emit(BlockListPartialChange.Add.Success(savedBlock))
            }.catch { emit(BlockListPartialChange.Add.Failure(it)) }

        private fun BlockListUiIntent.Delete.producePartialChange(): Flow<BlockListPartialChange.Delete> =
            flow<BlockListPartialChange.Delete> {
                blockRepository.removeBlock(id)
                emit(BlockListPartialChange.Delete.Success(id))
            }.catch { emit(BlockListPartialChange.Delete.Failure(it)) }
    }
}

sealed interface BlockListUiIntent : UiIntent {
    object Load : BlockListUiIntent

    data class Add(
        val category: Int,
        val keywords: List<String>,
        val isRegex: Boolean = false,
        val type: Int = Block.TYPE_KEYWORD
    ) : BlockListUiIntent

    data class Delete(
        val id: Long,
    ) : BlockListUiIntent
}

sealed interface BlockListPartialChange : PartialChange<BlockListUiState> {
    sealed class Load : BlockListPartialChange {
        override fun reduce(oldState: BlockListUiState): BlockListUiState =
            when (this) {
                Start -> oldState.copy(isLoading = true)
                is Success -> oldState.copy(
                    isLoading = false,
                    blackList = blackList,
                    whiteList = whiteList
                )

                is Failure -> oldState.copy(isLoading = false)
            }

        object Start : Load()

        data class Success(val blackList: List<Block>, val whiteList: List<Block>) : Load()

        data class Failure(val error: Throwable) : Load()
    }

    sealed class Add : BlockListPartialChange {
        override fun reduce(oldState: BlockListUiState): BlockListUiState =
            when (this) {
                is Success -> {
                    val newBlackList =
                        if (item.category == Block.CATEGORY_BLACK_LIST) {
                            oldState.blackList + item
                        } else {
                            oldState.blackList
                        }
                    val newWhiteList =
                        if (item.category == Block.CATEGORY_WHITE_LIST) {
                            oldState.whiteList + item
                        } else {
                            oldState.whiteList
                        }
                    oldState.copy(blackList = newBlackList, whiteList = newWhiteList)
                }

                is Failure -> oldState
            }

        data class Success(val item: Block) : Add()

        data class Failure(val error: Throwable) : Add()
    }

    sealed class Delete : BlockListPartialChange {
        override fun reduce(oldState: BlockListUiState): BlockListUiState =
            when (this) {
                is Success -> {
                    val newBlackList = oldState.blackList.filterNot { it.id == deletedId }
                    val newWhiteList = oldState.whiteList.filterNot { it.id == deletedId }
                    oldState.copy(blackList = newBlackList, whiteList = newWhiteList)
                }

                is Failure -> oldState
            }

        data class Success(val deletedId: Long) : Delete()

        data class Failure(val error: Throwable) : Delete()
    }
}

data class BlockListUiState(
    val isLoading: Boolean = true,
    val blackList: List<Block> = emptyList(),
    val whiteList: List<Block> = emptyList(),
) : UiState

sealed interface BlockListUiEvent : UiEvent {
    data class Toast(val message: String) : BlockListUiEvent

    sealed interface Success : BlockListUiEvent {
        object Add : Success
        object Delete : Success
    }
}