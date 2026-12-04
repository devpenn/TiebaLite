package com.huanchengfly.tieba.post.di

import com.huanchengfly.tieba.post.ui.page.settings.SettingsBlockRepository
import com.huanchengfly.tieba.post.ui.page.settings.SettingsBridge
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsBridgeModule {
    @Binds
    abstract fun bindSettingsBridge(impl: AppSettingsBridge): SettingsBridge

    @Binds
    abstract fun bindSettingsBlockRepository(impl: AppSettingsBlockRepository): SettingsBlockRepository
}
