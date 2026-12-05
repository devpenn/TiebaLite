package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.LoginBean
import com.huanchengfly.tieba.post.api.models.protos.User as ProtoUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountAuthGatewayBridge @Inject constructor() : AccountAuthGateway {
    override fun loginFlow(bduss: String, sToken: String): Flow<LoginBean> =
        TiebaApi.getInstance().loginFlow(bduss, sToken)

    override fun initNickNameFlow(bduss: String, sToken: String): Flow<Unit> =
        TiebaApi.getInstance().initNickNameFlow(bduss, sToken).map { }

    override fun fetchUserInfo(uid: Long, bduss: String, sToken: String): Flow<ProtoUser> {
        require(uid > 0) { "user id must be positive" }
        return TiebaApi.getInstance()
            .getUserInfoFlow(uid, bduss, sToken)
            .map { checkNotNull(it.data_?.user) }
    }

    override fun fetchZid(): Flow<String> = SofireUtils.fetchZid()
}
