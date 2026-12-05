package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.LoginBean
import com.huanchengfly.tieba.post.models.database.Account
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

    override fun fetchAccount(
        bduss: String,
        sToken: String,
        cookie: String?,
    ): Flow<Account> {
        val base = Account(
            bduss = bduss,
            sToken = sToken,
            cookie = cookie ?: "",
            uid = "0",
        )
        return TiebaApi.getInstance()
            .getUserInfoFlow(0L, bduss, sToken)
            .map { checkNotNull(it.data_?.user) }
            .map { user ->
                val uid = user.id
                check(uid > 0)
                check(user.name.isNotBlank())
                base.copy(
                    uid = uid.toString(),
                    name = user.name,
                    nameShow = user.nameShow,
                    portrait = user.portrait,
                )
            }
    }

    override fun fetchZid(): Flow<String> = SofireUtils.fetchZid()
}
