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
import com.huanchengfly.tieba.post.utils.ThemeUtil.TRANSLUCENT_THEME_LIGHT
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty


open class AppPreferencesUtils private constructor(ctx: Context) {
    companion object {
        private var instance: AppPreferencesUtils? = null

        fun getInstance(context: Context): AppPreferencesUtils {
            return instance ?: AppPreferencesUtils(context.applicationContext).also {
                instance = it
            }
        }
    }

    // 持 applicationContext 的弱引用（与原版一致，避免泄漏）；getInstance 已确保传入 app 级
    // context，进程存活期间引用不会丢失。
    private val contextWeakReference = java.lang.ref.WeakReference(ctx)

    private val context: Context
        get() = contextWeakReference.get()!!

    private val preferencesDataStore: DataStore<Preferences>
        get() = context.dataStore

    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    var userLikeLastRequestUnix by DataStoreDelegates.long(defaultValue = 0L)

    var ignoreBatteryOptimizationsDialog by DataStoreDelegates.boolean(defaultValue = false)

    var appIcon by DataStoreDelegates.string(
        defaultValue = LauncherIcons.DEFAULT_ICON,
        key = AppIconUtil.PREF_KEY_APP_ICON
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

    var theme by DataStoreDelegates.string(defaultValue = ThemeUtil.THEME_DEFAULT)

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

    private object DataStoreDelegates {
        fun <T> preference(
            defaultValue: T,
            key: String? = null,
            toKey: (String) -> Preferences.Key<T>,
            readFrom: (Preferences, Preferences.Key<T>, T) -> T,
            writeTo: (MutablePreferences, Preferences.Key<T>, T) -> Unit
        ): ReadWriteProperty<AppPreferencesUtils, T> =
            object : ReadWriteProperty<AppPreferencesUtils, T> {
                private var prefValue = defaultValue
                private var initialized = false

                override fun getValue(thisRef: AppPreferencesUtils, property: KProperty<*>): T {
                    val finalKey = key ?: property.name
                    if (!initialized) {
                        initialized = true
                        prefValue = thisRef.preferencesDataStore
                            .readValue(toKey(finalKey), readFrom, defaultValue)
                        thisRef.preferencesDataStore
                            .observeValue(thisRef.coroutineScope, toKey(finalKey), readFrom, defaultValue) {
                                prefValue = it
                            }
                    }
                    return prefValue
                }

                override fun setValue(
                    thisRef: AppPreferencesUtils,
                    property: KProperty<*>,
                    value: T
                ) {
                    prefValue = value
                    thisRef.preferencesDataStore
                        .writeValue(thisRef.coroutineScope, toKey(key ?: property.name), writeTo, value)
                }
            }

        private fun <T> DataStore<Preferences>.readValue(
            key: Preferences.Key<T>,
            readFrom: (Preferences, Preferences.Key<T>, T) -> T,
            default: T
        ): T = runBlocking {
            readFrom(data.first(), key, default)
        }

        private fun <T> DataStore<Preferences>.observeValue(
            scope: CoroutineScope,
            key: Preferences.Key<T>,
            readFrom: (Preferences, Preferences.Key<T>, T) -> T,
            default: T,
            onUpdate: (T) -> Unit
        ) {
            scope.launch {
                data
                    .map { readFrom(it, key, default) }
                    .distinctUntilChanged()
                    .collect { onUpdate(it) }
            }
        }

        private fun <T> DataStore<Preferences>.writeValue(
            scope: CoroutineScope,
            key: Preferences.Key<T>,
            writeTo: (MutablePreferences, Preferences.Key<T>, T) -> Unit,
            value: T
        ) {
            scope.launch {
                edit { writeTo(it, key, value) }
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