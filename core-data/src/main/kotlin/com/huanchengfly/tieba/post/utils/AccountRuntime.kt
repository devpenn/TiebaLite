package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.api.models.LoginBean
import com.huanchengfly.tieba.post.api.models.protos.User as ProtoUser
import com.huanchengfly.tieba.post.models.database.Account
import kotlinx.coroutines.flow.Flow

interface AccountAuthGateway {
    fun loginFlow(bduss: String, sToken: String): Flow<LoginBean>
    fun initNickNameFlow(bduss: String, sToken: String): Flow<Unit>
    fun fetchUserInfo(uid: Long, bduss: String, sToken: String): Flow<ProtoUser>
    fun fetchZid(): Flow<String>
}

object AccountRuntime {
    var authGateway: AccountAuthGateway? = null

    fun requireAuthGateway(): AccountAuthGateway =
        checkNotNull(authGateway) { "AccountAuthGateway is not initialized" }
}
