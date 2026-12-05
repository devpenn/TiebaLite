package com.huanchengfly.tieba.post.utils

import android.content.Context
import android.content.Intent
import android.util.Log
import android.webkit.CookieManager
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import com.huanchengfly.tieba.post.api.models.LoginBean
import com.huanchengfly.tieba.post.api.Error
import com.huanchengfly.tieba.post.api.retrofit.exception.TiebaLocalException
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.models.database.Account
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.UUID

@Stable
object AccountUtil {
    const val TAG = "AccountUtil"
    const val ACTION_SWITCH_ACCOUNT = "com.huanchengfly.tieba.post.action.SWITCH_ACCOUNT"

    val LocalAccount = staticCompositionLocalOf<Account?> { null }
    val AllAccounts = staticCompositionLocalOf<List<Account>> { emptyList() }

    @Composable
    fun LocalAccountProvider(content: @Composable () -> Unit) {
        val account by mutableCurrentAccountState
        val allAccounts by mutableAllAccountsState
        CompositionLocalProvider(
            LocalAccount provides account,
            AllAccounts provides allAccounts
        ) {
            content()
        }
    }

    @set:Synchronized
    private var mutableCurrentAccountState: MutableState<Account?> = mutableStateOf(null)

    private var mutableAllAccountsState: MutableState<List<Account>> = mutableStateOf(emptyList())

    val currentAccount
        get() = mutableCurrentAccountState.value

    val allAccounts: List<Account>
        get() = mutableAllAccountsState.value

    fun init(context: Context) {
        val account = runCatching {
            val loginUser =
                context.getSharedPreferences("accountData", Context.MODE_PRIVATE).getInt("now", -1)
            if (loginUser == -1) {
                null
            } else getAccountInfo(loginUser)
        }.onFailure { exception ->
            Log.w(TAG, "failed to restore current account", exception)
        }.getOrNull()
        mutableCurrentAccountState.value = account
        mutableAllAccountsState.value = runBlocking(Dispatchers.IO) { DatabaseUtil.getAllAccounts() }
    }

    @JvmStatic
    fun getLoginInfo(): Account? {
        return currentAccount
    }

    @JvmStatic
    fun <T> getAccountInfo(getter: Account.() -> T): T? {
        return currentAccount?.getter()
    }

    fun newAccount(uid: String, account: Account, callback: (Long) -> Unit) {
        AppScope.launch {
            runCatching {
                val newId = DatabaseUtil.upsertAccountByUid(account)
                mutableAllAccountsState.value = DatabaseUtil.getAllAccounts()
                callback(newId)
            }.onFailure { exception ->
                Log.e(TAG, "failed to save account uid=$uid", exception)
                callback(-1L)
            }
        }
    }

    private fun getAccountInfo(accountId: Int): Account {
        return runBlocking(Dispatchers.IO) { DatabaseUtil.getAccountById(accountId) } ?: Account()
    }

    @JvmStatic
    fun getAccountInfoByUid(uid: String): Account? {
        return runBlocking(Dispatchers.IO) { DatabaseUtil.getAccountByUid(uid) }
    }

    @JvmStatic
    fun getAccountInfoByBduss(bduss: String): Account {
        return runBlocking(Dispatchers.IO) { DatabaseUtil.getAccountByBduss(bduss) } ?: Account()
    }

    @JvmStatic
    fun isLoggedIn(): Boolean {
        return getLoginInfo() != null
    }

    @JvmStatic
    fun switchAccount(context: Context, id: Int): Boolean {
        context.sendBroadcast(Intent().setAction(ACTION_SWITCH_ACCOUNT))
        val account = runCatching { getAccountInfo(id) }
            .onFailure { exception ->
                Log.w(TAG, "failed to load account id=$id", exception)
            }.getOrNull() ?: return false
        mutableCurrentAccountState.value = account
        AppScope.launch {
            emitGlobalEvent(GlobalEvent.AccountSwitched)
        }
        return context.getSharedPreferences("accountData", Context.MODE_PRIVATE).edit()
            .putInt("now", id).commit()
    }

    private fun updateAccount(
        account: Account,
        loginBean: LoginBean,
    ) {
        account.apply {
            uid = loginBean.user.id
            name = loginBean.user.name
            portrait = loginBean.user.portrait
            tbs = loginBean.anti.tbs
            if (uuid.isNullOrBlank()) uuid = UUID.randomUUID().toString()
        }
    }

    fun fetchAccountFlow(account: Account = getLoginInfo()!!): Flow<Account> {
        return fetchAccountFlow(account.bduss, account.sToken, account.cookie)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun fetchAccountFlow(
        bduss: String,
        sToken: String,
        cookie: String? = null
    ): Flow<Account> {
        return createAccountFetchFlow(
            gateway = AccountRuntime.requireAuthGateway(),
            bduss = bduss,
            sToken = sToken,
            cookie = cookie,
            existingAccountByUid = ::getAccountInfoByUid,
            persistAccount = { account ->
                DatabaseUtil.upsertAccountByUid(account)
                mutableAllAccountsState.value = DatabaseUtil.getAllAccounts()
            },
            onUserInfoFailure = { account, exception ->
                Log.w(
                    TAG,
                    "failed to supplement account uid=${account.uid}; completing with login identity",
                    exception,
                )
            }
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    internal fun createAccountFetchFlow(
        gateway: AccountAuthGateway,
        bduss: String,
        sToken: String,
        cookie: String?,
        existingAccountByUid: (String) -> Account?,
        persistAccount: suspend (Account) -> Unit,
        onUserInfoFailure: (Account, Throwable) -> Unit = { _, _ -> },
    ): Flow<Account> {
        return gateway
            .loginFlow(bduss, sToken)
            .zip(gateway.initNickNameFlow(bduss, sToken)) { loginBean, _ ->
                existingAccountByUid(loginBean.user.id)?.apply {
                    this.bduss = bduss
                    this.sToken = sToken
                    this.cookie = cookie ?: getBdussCookie(bduss)
                    updateAccount(this, loginBean)
                } ?: Account(
                    uid = loginBean.user.id,
                    name = loginBean.user.name,
                    bduss = bduss,
                    tbs = loginBean.anti.tbs,
                    portrait = loginBean.user.portrait,
                    sToken = sToken,
                    cookie = cookie ?: getBdussCookie(bduss),
                )
                    .requireLoginIdentity(requireTbs = true)
            }
            .zip(gateway.fetchZid()) { account, zid ->
                account.apply { this.zid = zid }
            }
            .flatMapConcat { account ->
                gateway.fetchUserInfo(account.uid.toLong(), account.bduss, account.sToken)
                    .map { user ->
                        account.apply {
                            nameShow = user.nameShow
                            portrait = user.portrait
                        }
                    }
                    .catch { exception ->
                        onUserInfoFailure(account, exception)
                        emit(account)
                    }
            }
            .onEach(persistAccount)
            .flowOn(Dispatchers.IO)
    }

    fun parseCookie(cookie: String): Map<String, String> {
        return cookie
            .split(";")
            .map { it.trim().split("=") }
            .filter { it.size > 1 }
            .associate { it.first() to it.drop(1).joinToString("=") }
    }

    @JvmStatic
    fun updateLoginInfo(cookie: String): Boolean {
        val cookies = parseCookie(cookie).mapKeys { it.key.uppercase() }
        val bduss = cookies["BDUSS"]
        val sToken = cookies["STOKEN"]
        if (bduss != null && sToken != null) {
            val account = getAccountInfoByBduss(bduss)
            runBlocking(Dispatchers.IO) {
                DatabaseUtil.updateAccount(
                    account.apply {
                        this.sToken = sToken
                        this.cookie = cookie
                    }
                )
            }
            return true
        }
        return false
    }

    fun exit(context: Context) {
        var accounts = allAccounts
        var account = getLoginInfo() ?: return
        runBlocking(Dispatchers.IO) { DatabaseUtil.deleteAccount(account) }
        CookieManager.getInstance().removeAllCookies(null)
        if (accounts.size > 1) {
            accounts = allAccounts
            account = accounts[0]
            switchAccount(context, account.id)
            Toast.makeText(context, "退出登录成功，已切换至账号 " + account.nameShow, Toast.LENGTH_SHORT).show()
            return
        }
        mutableCurrentAccountState.value = null
        context.getSharedPreferences("accountData", Context.MODE_PRIVATE).edit().clear().commit()
        Toast.makeText(context, "退出登录成功，请重新登录", Toast.LENGTH_SHORT).show()
    }

    fun getSToken(): String? {
        val account = getLoginInfo()
        return account?.sToken
    }

    fun getCookie(): String? {
        val account = getLoginInfo()
        return account?.cookie
    }

    fun getUid(): String? {
        val account = getLoginInfo()
        return account?.uid
    }

    fun getBduss(): String? {
        val account = getLoginInfo()
        return account?.bduss
    }

    @JvmStatic
    fun getBdussCookie(): String? {
        val bduss = getBduss()
        return if (bduss != null) {
            getBdussCookie(bduss)
        } else null
    }

    fun getBdussCookie(bduss: String): String {
        return "BDUSS=$bduss; Path=/; Max-Age=315360000; Domain=.baidu.com; Httponly"
    }
}

internal fun Account.withIdentityFrom(base: Account): Account =
    base.copy(
        id = if (id == 0) base.id else id,
        uid = uid.ifBlank { base.uid },
        name = name.ifBlank { base.name },
        portrait = portrait.ifBlank { base.portrait },
        tbs = tbs.ifBlank { base.tbs },
        nameShow = nameShow ?: base.nameShow,
        bduss = bduss.ifBlank { base.bduss },
        sToken = sToken.ifBlank { base.sToken },
        cookie = cookie.ifBlank { base.cookie },
        intro = intro ?: base.intro,
        sex = sex ?: base.sex,
        fansNum = fansNum ?: base.fansNum,
        postNum = postNum ?: base.postNum,
        threadNum = threadNum ?: base.threadNum,
        concernNum = concernNum ?: base.concernNum,
        tbAge = tbAge ?: base.tbAge,
        age = age ?: base.age,
        birthdayShowStatus = birthdayShowStatus ?: base.birthdayShowStatus,
        birthdayTime = birthdayTime ?: base.birthdayTime,
        constellation = constellation ?: base.constellation,
        tiebaUid = tiebaUid ?: base.tiebaUid,
        loadSuccess = loadSuccess || base.loadSuccess,
        uuid = uuid?.takeIf { it.isNotBlank() } ?: base.uuid,
        zid = zid?.takeIf { it.isNotBlank() } ?: base.zid,
    )

internal fun Account.requireLoginIdentity(requireTbs: Boolean): Account {
    val uidValue = uid.toLongOrNull()
    if (uidValue == null || uidValue <= 0 || name.isBlank() || (requireTbs && tbs.isBlank())) {
        throw TiebaLocalException(Error.ERROR_UNKNOWN, "登录结果缺少用户身份")
    }
    return this
}
