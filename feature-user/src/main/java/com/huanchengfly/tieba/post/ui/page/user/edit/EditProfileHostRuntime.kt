package com.huanchengfly.tieba.post.ui.page.user.edit

import android.app.Activity
import android.content.Intent
import android.net.Uri

object EditProfileHostRuntime {
    var isPhotoPickerPreferred: () -> Boolean = { false }
    var portraitIntent: (Activity) -> Intent? = { null }
    var requestStoragePermission: (Activity, () -> Unit, () -> Unit) -> Unit = { _, _, _ -> }
    var statusBarFontDark: () -> Boolean = { false }
    var navigationBarFontDark: () -> Boolean = { false }
}
