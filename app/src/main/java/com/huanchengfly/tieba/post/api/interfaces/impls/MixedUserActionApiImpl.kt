package com.huanchengfly.tieba.post.api.interfaces.impls

import com.huanchengfly.tieba.post.api.interfaces.UserActionApi
import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.models.GetUserBlackInfoBean
import com.huanchengfly.tieba.post.api.models.PermissionListBean
import com.huanchengfly.tieba.post.api.retrofit.RetrofitTiebaApi
import com.huanchengfly.tieba.post.toJson
import kotlinx.coroutines.flow.Flow

object MixedUserActionApiImpl : UserActionApi {
    override fun setUserBlackFlow(
        blackUid: Long,
        tbs: String,
        permList: PermissionListBean
    ): Flow<CommonResponse> =
        RetrofitTiebaApi.OFFICIAL_TIEBA_API.setUserBlackFlow(
            blackUid,
            tbs,
            permList.toJson()
        )


    override fun getUserBlackInfoFlow(
        blackUid: Long
    ): Flow<GetUserBlackInfoBean> =
        RetrofitTiebaApi.OFFICIAL_TIEBA_API.getUserBlackFlow(
            blackUid
        )
}
