package com.huanchengfly.tieba.post.arch

import androidx.lifecycle.LifecycleOwner

interface UiEventHost : LifecycleOwner {
    fun handleCommonEvent(event: CommonUiEvent)
}
