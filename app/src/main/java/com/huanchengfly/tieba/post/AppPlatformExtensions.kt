package com.huanchengfly.tieba.post

import android.animation.LayoutTransition
import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.res.Configuration
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.content.res.Configuration.SCREENLAYOUT_SIZE_MASK
import android.os.Build
import android.view.View
import android.view.ViewGroup
import androidx.annotation.ColorRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import com.huanchengfly.tieba.post.utils.MD5Util
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.roundToInt

fun String.toMD5(): String = MD5Util.toMd5(this)

fun ByteArray.toMD5(): String = MD5Util.toMd5(this)

fun Context.getColorCompat(@ColorRes id: Int): Int = ContextCompat.getColor(this, id)

fun Context.getColorStateListCompat(id: Int): ColorStateList =
    AppCompatResources.getColorStateList(this, id)

fun ViewGroup.enableChangingLayoutTransition() {
    layoutTransition = LayoutTransition().apply {
        enableTransitionType(LayoutTransition.CHANGING)
    }
}

fun View.getLocationInWindow(): IntArray = IntArray(2).apply { getLocationInWindow(this) }

val Configuration.isPortrait: Boolean
    get() = orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT

val Configuration.isLandscape: Boolean
    get() = orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

val Configuration.isTablet: Boolean
    get() = (screenLayout and SCREENLAYOUT_SIZE_MASK) >= android.content.res.Configuration.SCREENLAYOUT_SIZE_LARGE

val Context.isTablet: Boolean
    get() = resources.configuration.isTablet

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun pendingIntentFlagMutable(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0

fun pendingIntentFlagImmutable(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0

fun <T> ImmutableList<T>.removeAt(index: Int): ImmutableList<T> =
    toMutableList().apply { removeAt(index) }.toImmutableList()
