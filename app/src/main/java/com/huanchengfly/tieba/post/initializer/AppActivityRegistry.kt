package com.huanchengfly.tieba.post.initializer

import android.app.Activity

/** App 生命周期内前台 Activity 的注册表。 */
object AppActivityRegistry {
    private val activities = mutableListOf<Activity>()

    fun add(activity: Activity) {
        if (!activities.contains(activity)) activities.add(activity)
    }

    fun remove(activity: Activity, finish: Boolean = false) {
        if (activities.remove(activity) && finish) activity.finish()
    }

    fun removeAll() {
        activities.forEach { it.finish() }
    }
}
