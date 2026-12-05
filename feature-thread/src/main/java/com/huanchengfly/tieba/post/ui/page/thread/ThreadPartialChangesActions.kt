package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.api.models.protos.updateAgreeStatus
import com.huanchengfly.tieba.post.api.models.protos.updateCollectStatus
import com.huanchengfly.tieba.post.arch.wrapImmutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.map

internal sealed class ToggleImmersiveMode : ThreadPartialChange {
    override fun reduce(oldState: ThreadUiState): ThreadUiState = when (this) {
        is Success -> oldState.copy(isImmersiveMode = isImmersiveMode)
    }

    data class Success(
        val isImmersiveMode: Boolean
    ) : ToggleImmersiveMode()
}

internal sealed class AddFavorite : ThreadPartialChange {
    override fun reduce(oldState: ThreadUiState): ThreadUiState {
        return when (this) {
            Start -> oldState
            is Success -> oldState.copy(
                threadInfo = oldState.threadInfo?.getImmutable {
                    updateCollectStatus(
                        newStatus = 1,
                        markPostId = markPostId
                    )
                }
            )

            is Failure -> oldState
        }
    }

    object Start : AddFavorite()

    data class Success(
        val markPostId: Long,
        val floor: Int
    ) : AddFavorite()

    data class Failure(
        val errorCode: Int,
        val errorMessage: String
    ) : AddFavorite()
}

internal sealed class RemoveFavorite : ThreadPartialChange {
    override fun reduce(oldState: ThreadUiState): ThreadUiState {
        return when (this) {
            Start -> oldState
            Success -> oldState.copy(
                threadInfo = oldState.threadInfo?.getImmutable {
                    updateCollectStatus(
                        newStatus = 0,
                        markPostId = 0
                    )
                }
            )

            is Failure -> oldState
        }
    }

    object Start : RemoveFavorite()

    object Success : RemoveFavorite()

    data class Failure(
        val errorCode: Int,
        val errorMessage: String
    ) : RemoveFavorite()
}

internal sealed class AgreeThread : ThreadPartialChange {
    override fun reduce(oldState: ThreadUiState): ThreadUiState {
        return when (this) {
            is Start -> oldState.copy(
                threadInfo = oldState.threadInfo?.getImmutable {
                    updateAgreeStatus(hasAgree = if (hasAgree) 1 else 0)
                }
            )

            is Success -> oldState.copy(
                threadInfo = oldState.threadInfo?.getImmutable {
                    updateAgreeStatus(hasAgree = if (hasAgree) 1 else 0)
                }
            )

            is Failure -> oldState.copy(
                threadInfo = oldState.threadInfo?.getImmutable {
                    updateAgreeStatus(hasAgree = if (hasAgree) 1 else 0)
                }
            )
        }
    }

    data class Start(
        val hasAgree: Boolean
    ) : AgreeThread()

    data class Success(
        val hasAgree: Boolean
    ) : AgreeThread()

    data class Failure(
        val hasAgree: Boolean,
        val errorCode: Int,
        val errorMessage: String
    ) : AgreeThread()
}

internal sealed class PollThread : ThreadPartialChange {
    override fun reduce(oldState: ThreadUiState): ThreadUiState {
        return when (this) {

            is Success -> oldState.copy(
                threadInfo = oldState.threadInfo?.getImmutable {
                    this.copy(
                        poll_info = this.poll_info?.copy(
                            is_polled = if (isPolled) 1 else 0
                        )
                    )
                }
            )

            is Failure -> oldState
        }
    }

    data class Success(
        val isPolled: Boolean
    ) : PollThread()

    data class Failure(
        val isPolled: Boolean,
        val errorCode: Int,
        val errorMessage: String
    ) : PollThread()
}

internal sealed class AgreePost : ThreadPartialChange {
    private fun List<PostItemData>.updateAgreeStatus(
        postId: Long,
        hasAgree: Int
    ): ImmutableList<PostItemData> {
        return map { item ->
            val (holder) = item
            val (post) = holder
            if (post.id == postId) {
                item.copy(
                    post = post.updateAgreeStatus(hasAgree).wrapImmutable()
                )
            } else item
        }.toImmutableList()
    }

    override fun reduce(oldState: ThreadUiState): ThreadUiState {
        return when (this) {
            is Start -> oldState.copy(
                data = oldState.data.updateAgreeStatus(postId, if (hasAgree) 1 else 0)
            )

            is Success -> oldState.copy(
                data = oldState.data.updateAgreeStatus(postId, if (hasAgree) 1 else 0)
            )

            is Failure -> oldState.copy(
                data = oldState.data.updateAgreeStatus(postId, if (hasAgree) 1 else 0)
            )
        }
    }

    data class Start(
        val postId: Long,
        val hasAgree: Boolean
    ) : AgreePost()

    data class Success(
        val postId: Long,
        val hasAgree: Boolean
    ) : AgreePost()

    data class Failure(
        val postId: Long,
        val hasAgree: Boolean,
        val errorCode: Int,
        val errorMessage: String
    ) : AgreePost()
}

internal sealed class DeletePost : ThreadPartialChange {
    override fun reduce(oldState: ThreadUiState): ThreadUiState = when (this) {
        is Success -> {
            val deletedPostIndex = oldState.data.indexOfFirst { it.post.get { id } == postId }
            oldState.copy(
                data = oldState.data.removeAt(deletedPostIndex),
            )
        }

        is Failure -> oldState
    }

    data class Success(
        val postId: Long
    ) : DeletePost()

    data class Failure(
        val errorCode: Int,
        val errorMessage: String
    ) : DeletePost()
}

internal sealed class DeleteThread : ThreadPartialChange {
    override fun reduce(oldState: ThreadUiState): ThreadUiState = oldState

    object Success : DeleteThread()

    data class Failure(
        val errorCode: Int,
        val errorMessage: String
    ) : DeleteThread()
}
