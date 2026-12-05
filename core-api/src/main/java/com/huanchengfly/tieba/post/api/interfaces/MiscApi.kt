package com.huanchengfly.tieba.post.api.interfaces

import com.huanchengfly.tieba.post.api.models.GetForumListBean
import com.huanchengfly.tieba.post.api.models.MSignBean
import com.huanchengfly.tieba.post.api.models.Sync
import kotlinx.coroutines.flow.Flow

interface MiscApi {
    /**
     * 获得当前用户昵称（需登录）
     */
    fun getForumListFlow(): Flow<GetForumListBean>


    /**
     * 一键签到（官方）
     */
    fun mSign(
        forumIds: String,
        tbs: String
    ): Flow<MSignBean>


    fun syncFlow(clientId: String? = null): Flow<Sync>
}
