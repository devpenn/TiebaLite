package com.huanchengfly.tieba.post

import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import com.huanchengfly.tieba.post.ui.utils.DevicePosture
import kotlinx.coroutines.flow.Flow

val LocalNotificationCountFlow =
    staticCompositionLocalOf<Flow<Int>> { error("Notification count flow is not provided") }

val LocalDevicePosture =
    staticCompositionLocalOf<State<DevicePosture>> { error("Device posture is not provided") }
