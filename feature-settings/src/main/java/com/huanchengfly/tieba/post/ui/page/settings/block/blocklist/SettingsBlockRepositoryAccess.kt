package com.huanchengfly.tieba.post.ui.page.settings.block.blocklist

import android.content.Context
import com.huanchengfly.tieba.post.ui.page.settings.SettingsBlockRepository
import com.huanchengfly.tieba.post.ui.page.settings.SettingsBridgeEntryPoint
import dagger.hilt.android.EntryPointAccessors

fun Context.settingsBlockRepository(): SettingsBlockRepository =
    EntryPointAccessors.fromApplication(
        applicationContext,
        SettingsBridgeEntryPoint::class.java
    ).settingsBlockRepository()
