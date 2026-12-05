package com.huanchengfly.tieba.post

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import kotlin.math.roundToInt

private val Context.scaledDensity: Float
    get() = resources.displayMetrics.scaledDensity

fun Float.dpToPx(): Int = dpToPxFloat().roundToInt()

fun Float.dpToPxFloat(): Float =
    HostDisplayRuntime.density + 0.5f

fun Float.spToPx(context: Context = HostDisplayRuntime.context()): Int =
    (this * context.scaledDensity + 0.5f).roundToInt()

fun Float.spToPxFloat(context: Context = HostDisplayRuntime.context()): Float =
    this * context.scaledDensity + 0.5f

fun Float.pxToDp(): Int =
    (this / HostDisplayRuntime.density + 0.5f).roundToInt()

fun Float.pxToDpFloat(): Float =
    this / HostDisplayRuntime.density + 0.5f

fun Float.pxToSp(context: Context = HostDisplayRuntime.context()): Int =
    (this / context.scaledDensity + 0.5f).roundToInt()

fun Int.dpToPx(): Int = toFloat().dpToPx()

fun Int.spToPx(): Int = toFloat().spToPx()

fun Int.pxToDp(): Int = toFloat().pxToDp()

fun Int.pxToSp(context: Context = HostDisplayRuntime.context()): Int = toFloat().pxToSp(context)

fun Float.pxToSpFloat(): Float =
    this / HostDisplayRuntime.context().resources.displayMetrics.scaledDensity + 0.5f

fun Int.pxToSpFloat(): Float = toFloat().pxToSpFloat()

fun Int.pxToDpFloat(): Float = toFloat().pxToDpFloat()

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
