package com.huanchengfly.tieba.post.initializer

import android.content.Context
import com.huanchengfly.tieba.post.HostDisplayRuntime
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.NetworkRuntime
import com.huanchengfly.tieba.post.api.models.protos.PbContent
import com.huanchengfly.tieba.post.api.models.protos.ProtoTextRuntime
import com.huanchengfly.tieba.post.api.models.protos.renders
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.models.PhotoPathRuntime
import com.huanchengfly.tieba.post.toMD5
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity
import com.huanchengfly.tieba.post.ui.widgets.compose.ImageRuntime
import com.huanchengfly.tieba.post.utils.ClientUtils
import com.huanchengfly.tieba.post.utils.CoreIoRuntime
import com.huanchengfly.tieba.post.utils.EmoticonManager
import com.huanchengfly.tieba.post.utils.FileUtil
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.NetworkUtil
import com.huanchengfly.tieba.post.utils.appPreferences

fun Context.bindCoreRuntime() {
NetworkRuntime.userAgentProvider = { AppConfig.userAgent }
NetworkRuntime.unknownErrorMessage = getString(CoreUiR.string.error_unknown)
NetworkRuntime.connectivityTimeoutMessage = getString(R.string.connectivity_timeout)
NetworkRuntime.noInternetMessage = getString(R.string.no_internet_connectivity)
NetworkRuntime.isNetworkConnected = { NetworkUtil.isNetworkConnected(this) }
NetworkRuntime.baiduIdProvider = { ClientUtils.baiduId }
NetworkRuntime.saveBaiduId = { ClientUtils.saveBaiduId(this, it) }
NetworkRuntime.md5 = { it.toMD5() }
NetworkRuntime.screenHeightProvider = { AppScreenInfo.EXACT_SCREEN_HEIGHT }
NetworkRuntime.screenWidthProvider = { AppScreenInfo.EXACT_SCREEN_WIDTH }
PhotoPathRuntime.realPathFromUri = { context, uri -> FileUtil.getRealPathFromUri(context, uri) }
HostDisplayRuntime.density = AppScreenInfo.DENSITY
HostDisplayRuntime.screenWidth = AppScreenInfo.EXACT_SCREEN_WIDTH
HostDisplayRuntime.screenHeight = AppScreenInfo.EXACT_SCREEN_HEIGHT
HostDisplayRuntime.contextProvider = { this }
ImageRuntime.shouldLoad = { context: android.content.Context, skipNetworkCheck: Boolean ->
    val imageLoadSettings =
        context.appPreferences.imageLoadType?.toIntOrNull() ?: ImageUtil.SETTINGS_SMART_ORIGIN
    skipNetworkCheck ||
        imageLoadSettings == ImageUtil.SETTINGS_SMART_ORIGIN ||
        imageLoadSettings == ImageUtil.SETTINGS_ALL_ORIGIN ||
        (imageLoadSettings == ImageUtil.SETTINGS_SMART_LOAD && NetworkUtil.isWifiConnected(context))
}
ImageRuntime.mediaUrl = { context: android.content.Context, isSmallPic: Boolean, originUrl: String, smallPicUrls: List<String?> ->
    ImageUtil.getUrl(context, isSmallPic, originUrl, *smallPicUrls.toTypedArray())
}
ImageRuntime.picId = { ImageUtil.getPicId(it) }
ImageRuntime.onOpenPhotoView = { context, data ->
    context.goToActivity<PhotoViewActivity> {
        putExtra(PhotoViewActivity.EXTRA_PHOTO_VIEW_DATA, data)
    }
}
CoreIoRuntime.writeFile = { file: java.io.File, content: String, append: Boolean -> FileUtil.writeFile(file, content, append) }
CoreIoRuntime.bitmapToFile = { _: android.content.Context, bitmap: android.graphics.Bitmap, output: java.io.File, format: android.graphics.Bitmap.CompressFormat ->
    ImageUtil.bitmapToFile(bitmap, output, format).exists()
}
ProtoTextRuntime.registerEmoticon = { id, name -> EmoticonManager.registerEmoticon(id, name) }
ProtoTextRuntime.plainText = ::protoPlainText
}

internal fun protoPlainText(contents: List<PbContent>): String =
    contents.renders.joinToString("\n") { it.toString() }
