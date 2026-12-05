package com.huanchengfly.tieba.post

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.ImageDecoder
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.webkit.WebView
import com.huanchengfly.tieba.post.initializer.AppConfig
import com.huanchengfly.tieba.post.initializer.AppScreenInfo
import com.huanchengfly.tieba.post.initializer.ThemeDelegate
import androidx.annotation.Keep
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.toArgb
import com.github.panpf.sketch.Sketch
import com.github.panpf.sketch.SketchFactory
import com.github.panpf.sketch.datasource.AssetDataSource
import com.github.panpf.sketch.datasource.BasedFileDataSource
import com.github.panpf.sketch.datasource.ByteArrayDataSource
import com.github.panpf.sketch.datasource.ContentDataSource
import com.github.panpf.sketch.datasource.ResourceDataSource
import com.github.panpf.sketch.decode.DrawableDecodeResult
import com.github.panpf.sketch.decode.DrawableDecoder
import com.github.panpf.sketch.decode.GifAnimatedDrawableDecoder
import com.github.panpf.sketch.decode.GifMovieDrawableDecoder
import com.github.panpf.sketch.decode.HeifAnimatedDrawableDecoder
import com.github.panpf.sketch.decode.WebpAnimatedDrawableDecoder
import com.github.panpf.sketch.fetch.FetchResult
import com.github.panpf.sketch.http.OkHttpStack
import com.github.panpf.sketch.request.PauseLoadWhenScrollingDrawableDecodeInterceptor
import com.github.panpf.sketch.request.internal.RequestContext
import com.huanchengfly.tieba.post.components.ClipBoardLinkDetector
import com.huanchengfly.tieba.post.components.OAIDGetter

import com.huanchengfly.tieba.post.ui.common.theme.compose.ThemeClassifier
import com.huanchengfly.tieba.post.ui.common.theme.compose.ThemeRuntime
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity
import com.huanchengfly.tieba.post.ui.widgets.compose.HostUiRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.RouteRuntime
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountAuthGatewayBridge
import com.huanchengfly.tieba.post.utils.AccountRuntime
import com.huanchengfly.tieba.post.utils.AppIconUtil
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.api.NetworkRuntime
import com.huanchengfly.tieba.post.api.models.protos.ProtoTextRuntime
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.ui.page.photoview.MiscHostRuntime
import com.huanchengfly.tieba.post.ui.page.reply.MiscReplyRuntime
import com.huanchengfly.tieba.post.ui.page.webview.MiscWebViewRuntime
import com.huanchengfly.tieba.post.components.ImageUploader
import com.huanchengfly.tieba.post.components.dialogs.PermissionDialog
import com.huanchengfly.tieba.post.models.PermissionBean
import com.huanchengfly.tieba.post.models.PhotoPathRuntime
import com.huanchengfly.tieba.post.utils.CoreIoRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.HostActionRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.ImageRuntime
import com.huanchengfly.tieba.post.HostDisplayRuntime
import com.huanchengfly.tieba.post.utils.FileUtil
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.download
import com.huanchengfly.tieba.post.feature.main.MainFeatureRuntime
import com.huanchengfly.tieba.post.utils.CuidUtils
import com.huanchengfly.tieba.post.ui.page.user.edit.EditProfileHostRuntime
import com.huanchengfly.tieba.post.utils.PickMediasContract
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.requestPinShortcut
import com.huanchengfly.tieba.post.utils.PermissionUtils
import com.huanchengfly.tieba.post.utils.shouldUsePhotoPicker
import com.huanchengfly.tieba.post.utils.NetworkUtil
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.utils.isNetworkConnected
import com.huanchengfly.tieba.post.toMD5
import com.huanchengfly.tieba.post.utils.ClientUtils
import com.huanchengfly.tieba.post.utils.DataRuntime
import com.huanchengfly.tieba.post.utils.CrashUtil
import com.huanchengfly.tieba.post.utils.EmoticonManager
import com.huanchengfly.tieba.post.utils.SharedPreferencesUtil
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.compose.calcStatusBarColor
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.applicationMetaData
import dagger.hilt.android.HiltAndroidApp
import java.nio.ByteBuffer
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking


@HiltAndroidApp
class App : Application(), SketchFactory {
    private val mActivityList: MutableList<Activity> = mutableListOf()

    @RequiresApi(api = 28)
    private fun setWebViewPath(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val processName = getProcessName(context)
            if (applicationContext.packageName != processName) { //判断不等于默认进程名称
                WebView.setDataDirectorySuffix(processName!!)
            }
        }
    }

    private fun getProcessName(context: Context): String? {
        val manager = context.getSystemService(ACTIVITY_SERVICE) as ActivityManager
        for (processInfo in manager.runningAppProcesses) {
            if (processInfo.pid == Process.myPid()) {
                return processInfo.processName
            }
        }
        return null
    }

    override fun onCreate() {
        INSTANCE = this
        super.onCreate()
        DataRuntime.init(this)
        bindAppRuntime()
        AccountRuntime.authGateway = AccountAuthGatewayBridge()
        CrashUtil.CrashHandler.getInstance().init(this)
        warmUpDataStore()
        ClientUtils.init(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            setWebViewPath(this)
        }
        AccountUtil.init(this)
        AppConfig.init(this)
        val isSelfBuild = applicationMetaData.getBoolean("is_self_build")
        AppIconUtil.setIcon()
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        ThemeRuntime.themeSwitcher = ThemeDelegate
        ThemeRuntime.themeResolver = ThemeDelegate
        HostUiRuntime.statusBarColorTransformer = { it.calcStatusBarColor() }
        ThemeRuntime.classifier = object : ThemeClassifier {
            override val themeState: State<String>
                get() = ThemeUtil.themeState

            override val defaultTheme: String
                get() = ThemeUtil.THEME_DEFAULT

            override val translucentLightTheme: String
                get() = ThemeUtil.THEME_TRANSLUCENT_LIGHT

            override val translucentLightThemeValue: Int
                get() = ThemeUtil.TRANSLUCENT_THEME_LIGHT

            override val amoledDarkTheme: String
                get() = ThemeUtil.THEME_AMOLED_DARK

            override fun getCurrentTheme(theme: String): String =
                ThemeUtil.getCurrentTheme(theme)

            override fun isNightMode(theme: String): Boolean =
                ThemeUtil.isNightMode(theme)

            override fun isTranslucentTheme(theme: String): Boolean =
                ThemeUtil.isTranslucentTheme(theme)
        }
        ThemeUtils.init(ThemeDelegate)
        registerActivityLifecycleCallbacks(ClipBoardLinkDetector)
        registerActivityLifecycleCallbacks(OAIDGetter)
        thread {
            // 导出上次崩溃留档到 Download/TiebaLiteCrash（取证用，无日志则跳过）
            runCatching { CrashUtil.exportLastCrash(this@App) }
            runBlocking { BlockManager.init() }
            EmoticonManager.init(this@App)
        }
    }

    //解决魅族 Flyme 系统夜间模式强制反色
    @Keep
    fun mzNightModeUseOf(): Int = 2

    //禁止app字体大小跟随系统字体大小调节
    override fun getResources(): Resources {
        //INSTANCE = this
        val fontScale = appPreferences.fontScale
        val resources = super.getResources()
        if (resources.configuration.fontScale != fontScale) {
            val configuration = resources.configuration
            configuration.fontScale = fontScale
            resources.updateConfiguration(configuration, resources.displayMetrics)
        }
        return resources
    }

    /**
     * 添加Activity
     */
    fun addActivity(activity: Activity) {
        // 判断当前集合中不存在该Activity
        if (!mActivityList.contains(activity)) {
            mActivityList.add(activity) //把当前Activity添加到集合中
        }
    }

    /**
     * 销毁单个Activity
     */
    @JvmOverloads
    fun removeActivity(activity: Activity, finish: Boolean = false) {
        //判断当前集合中存在该Activity
        if (mActivityList.contains(activity)) {
            mActivityList.remove(activity) //从集合中移除
            if (finish) activity.finish() //销毁当前Activity
        }
    }

    /**
     * 销毁所有的Activity
     */
    fun removeAllActivity() {
        //通过循环，把集合中的所有Activity销毁
        for (activity in mActivityList) {
            activity.finish()
        }
    }


    companion object {
        const val TAG = "App"

        @JvmStatic
        var translucentBackground: Drawable? = null

        private val packageName: String
            get() = INSTANCE.packageName

        @JvmStatic
        lateinit var INSTANCE: App
            private set

        val isInitialized: Boolean
            get() = this::INSTANCE.isInitialized

        val isSystemNight: Boolean
            get() = nightMode == Configuration.UI_MODE_NIGHT_YES

        val isFirstRun: Boolean
            get() = SharedPreferencesUtil.get(SharedPreferencesUtil.SP_APP_DATA)
                .getBoolean("first", true)

        private val nightMode: Int
            get() = INSTANCE.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    }


    @SuppressLint("NewApi")
    override fun createSketch(): Sketch = Sketch.Builder(this).apply {
        httpStack(OkHttpStack.Builder().apply {
            userAgent(System.getProperty("http.agent"))
        }.build())
        components {
            addDrawableDecodeInterceptor(PauseLoadWhenScrollingDrawableDecodeInterceptor())

            val gifAnimatedFactory = GifAnimatedDrawableDecoder.Factory()
            val webpAnimatedFactory = WebpAnimatedDrawableDecoder.Factory()
            val heifAnimatedFactory = HeifAnimatedDrawableDecoder.Factory()
            //兼容单帧动图
            fun wrapDecoder(factory: DrawableDecoder.Factory) = object : DrawableDecoder.Factory {
                override fun create(
                    sketch: Sketch,
                    requestContext: RequestContext,
                    fetchResult: FetchResult
                ): DrawableDecoder? {
                    val animatedMimeTypes = setOf("image/gif", "image/webp", "image/heif")
                    if (fetchResult.mimeType !in animatedMimeTypes) return factory.create(
                        sketch,
                        requestContext,
                        fetchResult
                    )

                    val dataSource = fetchResult.dataSource

                    val isActuallyAnimated = try {
                        val source = when (dataSource) {
                            is AssetDataSource -> ImageDecoder.createSource(
                                sketch.context.assets,
                                dataSource.assetFileName
                            )

                            is ResourceDataSource -> ImageDecoder.createSource(
                                dataSource.resources,
                                dataSource.resId
                            )

                            is ContentDataSource -> ImageDecoder.createSource(
                                sketch.context.contentResolver,
                                dataSource.contentUri
                            )

                            is ByteArrayDataSource -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    ImageDecoder.createSource(dataSource.data)
                                } else {
                                    ImageDecoder.createSource(ByteBuffer.wrap(dataSource.data))
                                }
                            }

                            is BasedFileDataSource -> ImageDecoder.createSource(dataSource.getFile())

                            else -> null
                        }

                        if (source != null) {
                            var animated = false
                            ImageDecoder.decodeDrawable(source) { _, info, _ ->
                                animated = info.isAnimated
                            }
                            animated
                        } else {
                            false
                        }
                    } catch (e: Throwable) {
                        false
                    }

                    if (!isActuallyAnimated) {
                        return null
                    }

                    return factory.create(sketch, requestContext, fetchResult)
                }
            }

            addDrawableDecoder(wrapDecoder(gifAnimatedFactory))
            addDrawableDecoder(wrapDecoder(webpAnimatedFactory))
            addDrawableDecoder(wrapDecoder(heifAnimatedFactory))

            addDrawableDecoder(GifMovieDrawableDecoder.Factory())
        }
    }.build()
}
