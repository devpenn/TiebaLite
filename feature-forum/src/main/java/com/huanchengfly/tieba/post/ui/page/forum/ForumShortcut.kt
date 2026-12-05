package com.huanchengfly.tieba.post.ui.page.forum

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.github.panpf.sketch.request.LoadRequest
import com.github.panpf.sketch.request.LoadResult
import com.github.panpf.sketch.request.execute
import com.huanchengfly.tieba.post.feature.forum.R as FeatureForumR

suspend fun requestPinShortcut(
    context: Context,
    shortcutId: String,
    iconImageUri: String,
    label: String,
    shortcutIntent: Intent,
    onSuccess: () -> Unit = {},
    onFailure: (String) -> Unit = {}
) {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
        onFailure(context.getString(FeatureForumR.string.launcher_not_support_pin_shortcut))
        return
    }

    val imageResult = LoadRequest(context, iconImageUri).execute()
    if (imageResult !is LoadResult.Success) {
        onFailure(context.getString(FeatureForumR.string.load_shortcut_icon_fail))
        return
    }

    val shortcutInfo = ShortcutInfoCompat.Builder(context, shortcutId)
        .setIcon(IconCompat.createWithBitmap(imageResult.bitmap))
        .setIntent(shortcutIntent)
        .setShortLabel(label)
        .build()
    val result = ShortcutManagerCompat.requestPinShortcut(context, shortcutInfo, null)
    if (result) onSuccess() else {
        onFailure(context.getString(FeatureForumR.string.launcher_not_support_pin_shortcut))
    }
}
