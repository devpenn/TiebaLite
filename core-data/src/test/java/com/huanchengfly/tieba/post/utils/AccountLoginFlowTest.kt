package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.api.models.LoginBean
import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.models.protos.User as ProtoUser
import com.huanchengfly.tieba.post.api.retrofit.exception.TiebaApiException
import com.huanchengfly.tieba.post.api.retrofit.exception.TiebaLocalException
import com.huanchengfly.tieba.post.models.database.Account
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountLoginFlowTest {
    private class RecordingGateway(
        private val userInfo: Flow<ProtoUser>,
        private val loginBean: LoginBean = validLoginBean(),
    ) : AccountAuthGateway {
        val requestedUids = mutableListOf<Long>()
        val savedAccounts = mutableListOf<Account>()

        override fun loginFlow(bduss: String, sToken: String): Flow<LoginBean> =
            flowOf(loginBean)

        override fun initNickNameFlow(bduss: String, sToken: String): Flow<Unit> = flowOf(Unit)

        override fun fetchUserInfo(uid: Long, bduss: String, sToken: String): Flow<ProtoUser> =
            flow {
                requestedUids += uid
                emitAll(userInfo)
            }

        override fun fetchZid(): Flow<String> = flowOf("zid")

        private companion object {
            fun validLoginBean() = LoginBean(
            anti = LoginBean.Anti(tbs = "login-tbs"),
            ctime = 1,
            errorCode = "0",
            logid = 1L,
            serverTime = "",
            time = 1L,
            user = LoginBean.User(id = "123", name = "login-name", portrait = "login-portrait"),
        )
    }
    }

    @Test
    fun userInfoFailureCompletesLoginWithLoginIdentity(): Unit = runBlocking {
        val gateway = RecordingGateway(
            flow {
                throw TiebaApiException(CommonResponse(errorCode = 300000, errorMsg = "unknown user"))
            }
        )

        val account = AccountUtil.createAccountFetchFlow(
            gateway = gateway,
            bduss = "bduss",
            sToken = "stoken",
            cookie = "cookie",
            existingAccountByUid = { null },
            persistAccount = gateway.savedAccounts::add,
        ).toList().single()

        assertEquals(listOf(123L), gateway.requestedUids)
        assertEquals("123", account.uid)
        assertEquals("login-name", account.name)
        assertEquals("login-portrait", account.portrait)
        assertEquals("login-tbs", account.tbs)
        assertEquals("zid", account.zid)
        assertEquals(listOf("123"), gateway.savedAccounts.map { it.uid })
    }

    @Test
    fun emptyLoginUserThrowsBeforeUserInfoRequest(): Unit = runBlocking {
        val gateway = RecordingGateway(
            flowOf(ProtoUser(id = 456L, name = "proto-name", nameShow = "Proto", portrait = "proto")),
            LoginBean(
                anti = LoginBean.Anti(tbs = "login-tbs"),
                ctime = 1,
                errorCode = "0",
                logid = 1L,
                serverTime = "",
                time = 1L,
                user = LoginBean.User(id = "0", name = "", portrait = ""),
            ),
        )

        assertThrows(TiebaLocalException::class.java) {
            runBlocking {
                AccountUtil.createAccountFetchFlow(
                    gateway = gateway,
                    bduss = "bduss",
                    sToken = "stoken",
                    cookie = null,
                    existingAccountByUid = { null },
                    persistAccount = gateway.savedAccounts::add,
                ).toList()
            }
        }

        assertTrue(gateway.requestedUids.isEmpty())
        assertTrue(gateway.savedAccounts.isEmpty())
    }
}
