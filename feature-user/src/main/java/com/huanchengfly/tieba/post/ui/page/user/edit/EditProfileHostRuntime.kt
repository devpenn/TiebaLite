package com.huanchengfly.tieba.post.ui.page.user.edit

import android.app.Activity
import android.net.Uri

/**
 * Host-owned image selection and permission capabilities.
 *
 * 待总控绑定：MainActivity 需要把应用既有 Matisse/PhotoPicker 与 XXPermissions
 * 能力接到这里；当前默认实现保持 no-op，避免 feature 反向依赖 :app。
 */
object EditProfileHostRuntime {
    var isPhotoPickerPreferred: () -> Boolean = { false }
    var pickPortrait: (Activity, (Uri?) -> Unit) -> Unit = { _, _ -> }
    var requestStoragePermission: (Activity, () -> Unit, () -> Unit) -> Unit = { _, _, _ -> }
    var statusBarFontDark: () -> Boolean = { false }
    var navigationBarFontDark: () -> Boolean = { false }
}
