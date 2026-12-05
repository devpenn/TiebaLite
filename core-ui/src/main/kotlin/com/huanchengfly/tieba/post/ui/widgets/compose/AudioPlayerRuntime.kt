package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

typealias AudioPlayerRenderer = @Composable (String, Int, Modifier) -> Unit

val LocalAudioPlayer = staticCompositionLocalOf<AudioPlayerRenderer> {
    { url, duration, modifier ->
        Box(modifier) { Text("audio:$url:$duration") }
    }
}
