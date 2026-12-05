package com.huanchengfly.tieba.post.utils

import android.content.Context
import android.graphics.Bitmap
import java.io.File

/** Host-owned storage/image bridges for shared rich-text rendering. */
object CoreIoRuntime {
    var writeFile: (File, String, Boolean) -> Boolean = { _, _, _ -> false }
    var bitmapToFile: (Context, Bitmap, File, Bitmap.CompressFormat) -> Boolean = { _, _, _, _ -> false }
}
