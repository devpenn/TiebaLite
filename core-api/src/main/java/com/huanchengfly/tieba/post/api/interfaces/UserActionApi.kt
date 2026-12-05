package com.huanchengfly.tieba.post.api.interfaces

import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.models.GetUserBlackInfoBean
import com.huanchengfly.tieba.post.api.models.PermissionListBean
import kotlinx.coroutines.flow.Flow

interface UserActionApi {
    /**
     * 禁止用户互动（转、评、赞踩、@）
     * @param blackUid 用户id
     * @param tbs tbs（长）
     * @param permList 参数列表：关注，互动，私信。(0,允许 1,禁止)
     */
    fun setUserBlackFlow(
        blackUid: Long,
        tbs: String,
        permList: PermissionListBean,
    ): Flow<CommonResponse>


    /**
     * 查询单个用户的拉黑信息
     * @param blackUid 被查询用户portrait
     */
    fun getUserBlackInfoFlow(
        blackUid: Long
    ): Flow<GetUserBlackInfoBean>
}
