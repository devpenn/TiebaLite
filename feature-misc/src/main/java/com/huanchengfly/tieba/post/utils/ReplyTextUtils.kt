package com.huanchengfly.tieba.post.utils

import android.text.Spannable
import android.text.SpannableString
import android.widget.TextView
import com.huanchengfly.tieba.post.components.spans.EmoticonSpanV2
import com.huanchengfly.tieba.post.utils.EmoticonManager.getEmoticonDrawable
import com.huanchengfly.tieba.post.utils.EmoticonManager.getEmoticonIdByName
import java.util.regex.Pattern
import kotlin.math.roundToInt

/** Reply 专属 View 情绪文本渲染；不属于跨域 StringUtil 基座。 */
object ReplyTextUtils {
    @JvmStatic
    fun getEmoticonContent(
        tv: TextView,
        source: CharSequence?,
        emoticonType: Int = EmoticonUtil.EMOTICON_ALL_TYPE
    ): SpannableString {
        return try {
            if (source == null) return SpannableString("")
            val spannableString = if (source is SpannableString) source else SpannableString(source)
            val matcher = Pattern.compile(EmoticonUtil.getRegex(emoticonType)).matcher(spannableString)
            while (matcher.find()) {
                val key = matcher.group()
                val start = matcher.start()
                val id = getEmoticonIdByName(matcher.group(1) ?: "")
                val drawable = getEmoticonDrawable(tv.context, id)
                if (drawable != null) {
                    val size = (-tv.paint.ascent() + tv.paint.descent()).roundToInt()
                    spannableString.setSpan(
                        EmoticonSpanV2(drawable, size),
                        start,
                        start + key.length,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
            spannableString
        } catch (e: Exception) {
            e.printStackTrace()
            if (source is SpannableString) source else SpannableString(source ?: "")
        }
    }
}
