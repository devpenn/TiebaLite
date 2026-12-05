package com.huanchengfly.tieba.post.utils

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import androidx.core.content.ContextCompat
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.ui.common.theme.compose.ThemeRuntime

object CoreImagePlaceholder {
    private fun isNightMode(): Boolean {
        val classifier = ThemeRuntime.requireClassifier()
        return classifier.isNightMode(classifier.getCurrentTheme(classifier.themeState.value))
    }

    private fun Float.dpToPx(context: Context): Float =
        this * context.resources.displayMetrics.density

    fun get(context: Context, radius: Int): Drawable {
        val drawable = GradientDrawable()
        drawable.setColor(
            ContextCompat.getColor(
                context,
                if (isNightMode()) CoreUiR.color.color_place_holder_night else CoreUiR.color.color_place_holder,
            ),
        )
        drawable.cornerRadius = radius.toFloat().dpToPx(context)
        return drawable
    }

    fun get(context: Context, radius: Float): Drawable {
        val drawable = GradientDrawable()
        drawable.setColor(
            ContextCompat.getColor(
                context,
                if (isNightMode()) CoreUiR.color.color_place_holder_night else CoreUiR.color.color_place_holder,
            ),
        )
        drawable.cornerRadius = radius.dpToPx(context)
        return drawable
    }
}
