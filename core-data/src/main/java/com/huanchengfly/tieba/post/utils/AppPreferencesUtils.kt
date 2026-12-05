package com.huanchengfly.tieba.post.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.utils.PreferenceDefaults.TRANSLUCENT_THEME_LIGHT
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty


/**
 * 偏好读写门面：属性委托 + 单一共享 DataStore 观察者。
 *
 * - 读取：首次访问在调用线程同步读一次（runBlocking；DataStore 已在 App.onCreate 预热，
 *   之后 data.first() 为纯内存快照），随后走内存缓存
 * - 更新：全部已初始化委托由 **一条** data collector 统一分发（旧实现每属性各挂一条，
 *   60+ 常驻 collector；现在常驻 collector 只有 1 条）
 * - 写入：Dispatchers.IO 异步 edit，线程安全
 */
open class AppPreferencesUtils private constructor(ctx: Context) {
    companion object {
        @Volatile
        private var instance: AppPreferencesUtils? = null

        fun getInstance(context: Context): AppPreferencesUtils {
            return instance ?: synchronized(this) {
                instance ?: AppPreferencesUtils(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }

    // applicationContext 与进程同生命周期，直接持强引用即可
    private val appContext: Context = ctx.applicationContext

    private val preferencesDataStore: DataStore<Preferences>
        get() = appContext.dataStore

    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // ---- 单一共享观察者 ----

    private class DelegateEntry(val onUpdate: (Preferences) -> Unit)

    private val delegates = CopyOnWriteArrayList<DelegateEntry>()

    private val observerStarted = AtomicBoolean(false)

    /** 首个委托初始化时启动唯一一条 data collector，向所有已初始化委托分发快照 */
    private fun registerDelegate(entry: DelegateEntry) {
        delegates.add(entry)
        if (observerStarted.compareAndSet(false, true)) {
            coroutineScope.launch {
                preferencesDataStore.data.collect { prefs ->
                    delegates.forEach { it.onUpdate(prefs) }
                }
            }
        }
    }

    private fun <T> readSync(
        key: Preferences.Key<T>,
        readFrom: (Preferences, Preferences.Key<T>, T) -> T,
        default: T
    ): T = runBlocking {
        readFrom(preferencesDataStore.data.first(), key, default)
    }

    private fun <T> writeAsync(
        key: Preferences.Key<T>,
        writeTo: (MutablePreferences, Preferences.Key<T>, T) -> Unit,
        value: T
    ) {
        coroutineScope.launch {
            preferencesDataStore.edit { writeTo(it, key, value) }
        }
    }

    var userLikeLastRequestUnix by DataStoreDelegates.long(defaultValue = 0L)

    var ignoreBatteryOptimizationsDialog by DataStoreDelegates.boolean(defaultValue = false)

    /** 通知权限引导弹窗上次展示/操作时间（毫秒），7 天内不再重复打扰。 */
    var notificationPermissionPromptTime by DataStoreDelegates.long(
        defaultValue = 0L,
        key = "notification_permission_prompt_time",
    )

    var appIcon by DataStoreDelegates.string(
        defaultValue = LauncherIcons.DEFAULT_ICON,
        key = PreferenceDefaults.APP_ICON_KEY
    )

    var useThemedIcon by DataStoreDelegates.boolean(defaultValue = false)

    var autoSign by DataStoreDelegates.boolean(defaultValue = false, key = "auto_sign")

    var autoSignTime by DataStoreDelegates.string(
        defaultValue = "09:00",
        key = "auto_sign_time"
    )

    var blockVideo by DataStoreDelegates.boolean(defaultValue = false)

    var showFollowedOnly by DataStoreDelegates.boolean(defaultValue = false)

    // 启动时自动检查更新（GitHub Release 通道），默认开启。
    // 换新 key 而非沿用上游 checkCIUpdate：旧安装的 DataStore 可能带着上游时期的关闭值
    var autoCheckUpdate by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "auto_check_update",
    )

    var collectThreadSeeLz by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "collect_thread_see_lz"
    )

    var collectThreadDescSort by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "collect_thread_desc_sort"
    )

    var customPrimaryColor by DataStoreDelegates.string(key = "custom_primary_color")

    var customStatusBarFontDark by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "custom_status_bar_font_dark"
    )

    var toolbarPrimaryColor by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "custom_toolbar_primary_color"
    )

    var defaultSortType by DataStoreDelegates.string(
        key = "default_sort_type",
        defaultValue = "0"
    )

    var darkTheme by DataStoreDelegates.string(key = "dark_theme", defaultValue = "grey_dark")

    var doNotUsePhotoPicker by DataStoreDelegates.boolean(defaultValue = false)

    var useDynamicColorTheme by DataStoreDelegates.boolean(defaultValue = false)

    var followSystemNight by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "follow_system_night"
    )

    var fontScale by DataStoreDelegates.float(defaultValue = 1.0f)

    var forumFabFunction by DataStoreDelegates.string(defaultValue = "post")

    var hideBlockedContent by DataStoreDelegates.boolean(defaultValue = false)

    var hideExplore by DataStoreDelegates.boolean(defaultValue = false)

    var defaultStart by DataStoreDelegates.int(defaultValue = 0)

    var hideForumIntroAndStat by DataStoreDelegates.boolean(defaultValue = false)

    var incognitoMode by DataStoreDelegates.boolean(defaultValue = false)

    var hideMedia by DataStoreDelegates.boolean(defaultValue = false)

    var hideReply by DataStoreDelegates.boolean(defaultValue = false)

    var homePageScroll by DataStoreDelegates.boolean(defaultValue = false)

    var homePageShowHistoryForum by DataStoreDelegates.boolean(defaultValue = true)

    var imageDarkenWhenNightMode by DataStoreDelegates.boolean(defaultValue = true)

    var imageLoadType by DataStoreDelegates.string(
        key = "image_load_type",
        defaultValue = "0"
    )

    var imeHeight by DataStoreDelegates.int(defaultValue = 800)

    var liftUpBottomBar by DataStoreDelegates.boolean(defaultValue = true)

    var listItemsBackgroundIntermixed by DataStoreDelegates.boolean(defaultValue = true)

    var listSingle by DataStoreDelegates.boolean(defaultValue = false)

    var littleTail by DataStoreDelegates.string(key = "little_tail")

    var loadPictureWhenScroll by DataStoreDelegates.boolean(defaultValue = true)

    var oldTheme by DataStoreDelegates.string(key = "old_theme")

    var oksignSlowMode by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "oksign_slow_mode"
    )

    var oksignUseOfficialOksign by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "oksign_use_official_oksign"
    )

    var oksignFailAutoStop by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "oksign_fail_auto_stop"
    )

    var translationEndpoint by DataStoreDelegates.string(
        defaultValue = TranslationUtil.DEFAULT_ENDPOINT,
        key = "translation_endpoint"
    )

    var picWatermarkType by DataStoreDelegates.string(
        defaultValue = "2",
        key = "pic_watermark_type",
    )

    var postOrReplyWarning by DataStoreDelegates.boolean(defaultValue = true)

    var radius by DataStoreDelegates.int(defaultValue = 8)

    var signDay by DataStoreDelegates.int(defaultValue = -1, key = "sign_day")

    var showBlockTip by DataStoreDelegates.boolean(defaultValue = true)

    var showBothUsernameAndNickname by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "show_both_username_and_nickname"
    )

    var showExperimentalFeatures by DataStoreDelegates.boolean(defaultValue = false)

    var showShortcutInThread by DataStoreDelegates.boolean(defaultValue = true)

    var showTopForumInNormalList by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "show_top_forum_in_normal_list"
    )

    var statusBarDarker by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "status_bar_darker"
    )

    var theme by DataStoreDelegates.string(defaultValue = PreferenceDefaults.THEME_DEFAULT)

    var translucentBackgroundAlpha by DataStoreDelegates.int(
        defaultValue = 255,
        key = "translucent_background_alpha"
    )

    var translucentBackgroundBlur by DataStoreDelegates.int(key = "translucent_background_blur")

    var translucentBackgroundTheme by DataStoreDelegates.int(
        defaultValue = TRANSLUCENT_THEME_LIGHT,
        key = "translucent_background_theme"
    )

    var translucentThemeBackgroundPath by DataStoreDelegates.string(key = "translucent_theme_background_path")

    var translucentPrimaryColor by DataStoreDelegates.string(key = "translucent_primary_color")

    var useCustomTabs by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "use_custom_tabs"
    )

    var useWebView by DataStoreDelegates.boolean(defaultValue = true, key = "use_webview")

    /** 跨线程可见的值容器 */
    private class PrefValue<T>(initial: T) {
        @Volatile
        @JvmField
        var value: T = initial
    }

    private object DataStoreDelegates {
        fun <T> preference(
            defaultValue: T,
            key: String? = null,
            toKey: (String) -> Preferences.Key<T>,
            readFrom: (Preferences, Preferences.Key<T>, T) -> T,
            writeTo: (MutablePreferences, Preferences.Key<T>, T) -> Unit
        ): ReadWriteProperty<AppPreferencesUtils, T> =
            object : ReadWriteProperty<AppPreferencesUtils, T> {
                private val state = PrefValue(defaultValue)
                @Volatile
                private var initialized = false

                override fun getValue(thisRef: AppPreferencesUtils, property: KProperty<*>): T {
                    if (!initialized) {
                        synchronized(this) {
                            if (!initialized) {
                                val finalKey = toKey(key ?: property.name)
                                state.value =
                                    thisRef.readSync(finalKey, readFrom, defaultValue)
                                initialized = true
                                // 注册到共享观察者：此后任意写入都会更新本委托的内存值
                                thisRef.registerDelegate(DelegateEntry { prefs ->
                                    state.value = readFrom(prefs, finalKey, defaultValue)
                                })
                            }
                        }
                    }
                    return state.value
                }

                override fun setValue(
                    thisRef: AppPreferencesUtils,
                    property: KProperty<*>,
                    value: T
                ) {
                    state.value = value
                    thisRef.writeAsync(toKey(key ?: property.name), writeTo, value)
                }
            }

        fun int(defaultValue: Int = 0, key: String? = null) =
            preference(
                defaultValue,
                key,
                ::intPreferencesKey,
                { prefs, k, def -> prefs[k] ?: def },
                { prefs, k, v -> prefs[k] = v }
            )

        fun long(defaultValue: Long = 0L, key: String? = null) =
            preference(
                defaultValue,
                key,
                ::longPreferencesKey,
                { prefs, k, def -> prefs[k] ?: def },
                { prefs, k, v -> prefs[k] = v }
            )

        fun float(defaultValue: Float = 0F, key: String? = null) =
            preference(
                defaultValue,
                key,
                ::floatPreferencesKey,
                { prefs, k, def -> prefs[k] ?: def },
                { prefs, k, v -> prefs[k] = v }
            )

        fun boolean(defaultValue: Boolean = false, key: String? = null) =
            preference(
                defaultValue,
                key,
                ::booleanPreferencesKey,
                { prefs, k, def -> prefs[k] ?: def },
                { prefs, k, v -> prefs[k] = v }
            )

        @Suppress("UNCHECKED_CAST")
        fun string(defaultValue: String? = null, key: String? = null) =
            preference(
                defaultValue,
                key,
                { name -> stringPreferencesKey(name) as Preferences.Key<String?> },
                { prefs, k, def -> prefs[k] ?: def },
                { prefs, k, v -> if (v == null) prefs.remove(k) else prefs[k] = v }
            )
    }
}

val Context.appPreferences: AppPreferencesUtils
    get() = AppPreferencesUtils.getInstance(this)
