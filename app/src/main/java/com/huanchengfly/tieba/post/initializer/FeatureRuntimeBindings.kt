package com.huanchengfly.tieba.post.initializer

import android.content.Context
import android.os.Build
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.components.ImageUploader
import com.huanchengfly.tieba.post.components.dialogs.PermissionDialog
import com.huanchengfly.tieba.post.feature.main.MainFeatureRuntime
import com.huanchengfly.tieba.post.models.PermissionBean
import com.huanchengfly.tieba.post.ui.page.photoview.MiscHostRuntime
import com.huanchengfly.tieba.post.ui.page.reply.MiscReplyRuntime
import com.huanchengfly.tieba.post.ui.page.user.edit.EditProfileHostRuntime
import com.huanchengfly.tieba.post.ui.page.webview.MiscWebViewRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.HostActionRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.requestPinShortcut
import com.huanchengfly.tieba.post.utils.CuidUtils
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.download
import com.huanchengfly.tieba.post.utils.PermissionUtils
import com.huanchengfly.tieba.post.utils.PickMediasContract
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.shouldUsePhotoPicker

fun Context.bindFeatureRuntime() {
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
