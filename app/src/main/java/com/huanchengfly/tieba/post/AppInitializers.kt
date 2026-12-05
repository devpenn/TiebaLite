package com.huanchengfly.tieba.post

import com.huanchengfly.tieba.post.initializer.AppConfig
import com.huanchengfly.tieba.post.initializer.AppScreenInfo
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity
import com.huanchengfly.tieba.post.utils.ClientUtils
import com.huanchengfly.tieba.post.utils.CuidUtils
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.isNetworkConnected
import com.huanchengfly.tieba.post.toMD5
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import com.huanchengfly.tieba.post.components.ImageUploader
import com.huanchengfly.tieba.post.components.dialogs.PermissionDialog
import com.huanchengfly.tieba.post.feature.main.MainFeatureRuntime
import com.huanchengfly.tieba.post.models.PermissionBean
import com.huanchengfly.tieba.post.models.PhotoPathRuntime
import com.huanchengfly.tieba.post.ui.page.photoview.MiscHostRuntime
import com.huanchengfly.tieba.post.ui.page.reply.MiscReplyRuntime
import com.huanchengfly.tieba.post.ui.page.user.edit.EditProfileHostRuntime
import com.huanchengfly.tieba.post.ui.page.webview.MiscWebViewRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.HostActionRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.ImageRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.requestPinShortcut
import com.huanchengfly.tieba.post.api.NetworkRuntime
import com.huanchengfly.tieba.post.api.models.protos.ProtoTextRuntime
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.CoreIoRuntime
import com.huanchengfly.tieba.post.utils.DataRuntime
import com.huanchengfly.tieba.post.utils.EmoticonManager
import com.huanchengfly.tieba.post.utils.FileUtil
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.NetworkUtil
import com.huanchengfly.tieba.post.utils.PermissionUtils
import com.huanchengfly.tieba.post.utils.PickMediasContract
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.download
import com.huanchengfly.tieba.post.utils.shouldUsePhotoPicker
import com.huanchengfly.tieba.post.goToActivity

fun Context.bindAppRuntime() {
NetworkRuntime.userAgentProvider = { AppConfig.userAgent }
NetworkRuntime.unknownErrorMessage = getString(CoreUiR.string.error_unknown)
NetworkRuntime.connectivityTimeoutMessage = getString(R.string.connectivity_timeout)
NetworkRuntime.noInternetMessage = getString(R.string.no_internet_connectivity)
NetworkRuntime.isNetworkConnected = { isNetworkConnected() }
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
ProtoTextRuntime.plainText = { contents -> contents.plainText }
MainFeatureRuntime.newCuidProvider = { CuidUtils.getNewCuid() }
MainFeatureRuntime.isNightMode = { ThemeUtil.isNightMode() }
MainFeatureRuntime.switchNightMode = { ThemeUtil.switchNightMode() }
EditProfileHostRuntime.isPhotoPickerPreferred = { shouldUsePhotoPicker() }
EditProfileHostRuntime.portraitIntent = { activity ->
    PickMediasContract.createIntent(
        activity,
        PickMediasRequest(mediaType = PickMediasRequest.ImageOnly)
    )
}
EditProfileHostRuntime.requestStoragePermission = { activity, onGranted, onDenied ->
    PermissionUtils.askPermission(
        activity,
        PermissionUtils.PermissionData(
            permissions = when {
                Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> listOf(
                    PermissionUtils.READ_EXTERNAL_STORAGE,
                    PermissionUtils.WRITE_EXTERNAL_STORAGE
                )
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> listOf(
                    PermissionUtils.READ_EXTERNAL_STORAGE
                )
                else -> listOf(PermissionUtils.READ_MEDIA_IMAGES)
            },
            desc = getString(R.string.tip_permission_storage)
        ),
        onGranted
    )
}
EditProfileHostRuntime.statusBarFontDark = { ThemeUtil.isStatusBarFontDark() }
EditProfileHostRuntime.navigationBarFontDark = { ThemeUtil.isNavigationBarFontDark() }
MiscHostRuntime.statusBarFontDark = { ThemeUtil.isStatusBarFontDark() }
MiscHostRuntime.navigationBarFontDark = { ThemeUtil.isNavigationBarFontDark() }
MiscHostRuntime.downloadImage = { context, url, forShare, onUri ->
    ImageUtil.download(context, url, forShare) { uri -> onUri(uri) }
}
MiscReplyRuntime.uploadImages = { forumName, filePaths, isOriginImage ->
    ImageUploader(forumName).uploadImages(filePaths, isOriginImage)
}
MiscWebViewRuntime.askPermission = { context, permissions, description, onGranted, onDenied ->
    PermissionUtils.askPermission(
        context,
        PermissionUtils.PermissionData(permissions, description),
        description,
        onGranted,
        onDenied
    )
}
MiscWebViewRuntime.showPermissionDialog = { context, permissionId, data, title, iconRes, onGranted, onDenied ->
    PermissionDialog(
        context,
        PermissionBean(permissionId, data, title, iconRes)
    ).apply {
        setOnGrantedCallback { remember -> onGranted(remember) }
        setOnDeniedCallback { remember -> onDenied(remember) }
    }.show()
}
HostActionRuntime.pinShortcut = { context, id, icon, label, intent, onSuccess, onFailure ->
    requestPinShortcut(context, id, icon, label, intent, onSuccess, onFailure)
}
}
