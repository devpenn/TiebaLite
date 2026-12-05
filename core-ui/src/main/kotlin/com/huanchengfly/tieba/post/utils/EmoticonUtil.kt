package com.huanchengfly.tieba.post.utils

import androidx.annotation.DrawableRes
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withAnnotation
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import org.intellij.lang.annotations.RegExp
import java.util.regex.Pattern

object EmoticonUtil {
    const val EMOTICON_ALL_TYPE = 0
    const val EMOTICON_CLASSIC_TYPE = 1
    const val EMOTICON_EMOJI_TYPE = 2
    const val EMOTICON_ALL_WEB_TYPE = 3
    const val EMOTICON_CLASSIC_WEB_TYPE = 4
    const val EMOTICON_EMOJI_WEB_TYPE = 5
    const val INLINE_CONTENT_TAG = "androidx.compose.foundation.text.inlineContent"

    @RegExp
    private val REGEX_WEB = "\\(#(([\u4e00-\u9fa5\\w\u007e])+)\\)"

    @RegExp
    private val REGEX = "#\\((([一-龥\\w~])+)\\)"
    private val EMPTY_MAP: Map<String, Int> = emptyMap()
    private val EMOTICON_ALL_WEB_MAP: MutableMap<String, Int> = mutableMapOf()
    private val EMOTICON_CLASSIC_WEB_MAP: MutableMap<String, Int> = mutableMapOf()
    private val EMOTICON_EMOJI_WEB_MAP: MutableMap<String, Int> = mutableMapOf()

    init {
        EMOTICON_CLASSIC_WEB_MAP["(#滑稽)"] = CoreUiR.drawable.image_emoticon25
        EMOTICON_CLASSIC_WEB_MAP["(#呵呵)"] = CoreUiR.drawable.image_emoticon1
        EMOTICON_CLASSIC_WEB_MAP["(#哈哈)"] = CoreUiR.drawable.image_emoticon2
        EMOTICON_CLASSIC_WEB_MAP["(#啊)"] = CoreUiR.drawable.image_emoticon4
        EMOTICON_CLASSIC_WEB_MAP["(#开心)"] = CoreUiR.drawable.image_emoticon7
        EMOTICON_CLASSIC_WEB_MAP["(#酷)"] = CoreUiR.drawable.image_emoticon5
        EMOTICON_CLASSIC_WEB_MAP["(#汗)"] = CoreUiR.drawable.image_emoticon8
        EMOTICON_CLASSIC_WEB_MAP["(#怒)"] = CoreUiR.drawable.image_emoticon6
        EMOTICON_CLASSIC_WEB_MAP["(#鄙视)"] = CoreUiR.drawable.image_emoticon11
        EMOTICON_CLASSIC_WEB_MAP["(#不高兴)"] = CoreUiR.drawable.image_emoticon12
        EMOTICON_CLASSIC_WEB_MAP["(#泪)"] = CoreUiR.drawable.image_emoticon9
        EMOTICON_CLASSIC_WEB_MAP["(#吐舌)"] = CoreUiR.drawable.image_emoticon3
        EMOTICON_CLASSIC_WEB_MAP["(#黑线)"] = CoreUiR.drawable.image_emoticon10
        EMOTICON_CLASSIC_WEB_MAP["(#乖)"] = CoreUiR.drawable.image_emoticon28
        EMOTICON_CLASSIC_WEB_MAP["(#呼~)"] = CoreUiR.drawable.image_emoticon21
        EMOTICON_CLASSIC_WEB_MAP["(#花心)"] = CoreUiR.drawable.image_emoticon20
        EMOTICON_CLASSIC_WEB_MAP["(#惊哭)"] = CoreUiR.drawable.image_emoticon30
        EMOTICON_CLASSIC_WEB_MAP["(#惊讶)"] = CoreUiR.drawable.image_emoticon32
        EMOTICON_CLASSIC_WEB_MAP["(#狂汗)"] = CoreUiR.drawable.image_emoticon27
        EMOTICON_CLASSIC_WEB_MAP["(#冷)"] = CoreUiR.drawable.image_emoticon23
        EMOTICON_CLASSIC_WEB_MAP["(#勉强)"] = CoreUiR.drawable.image_emoticon26
        EMOTICON_CLASSIC_WEB_MAP["(#喷)"] = CoreUiR.drawable.image_emoticon33
        EMOTICON_CLASSIC_WEB_MAP["(#噗)"] = CoreUiR.drawable.image_emoticon89
        EMOTICON_CLASSIC_WEB_MAP["(#钱)"] = CoreUiR.drawable.image_emoticon14
        EMOTICON_CLASSIC_WEB_MAP["(#生气)"] = CoreUiR.drawable.image_emoticon31
        EMOTICON_CLASSIC_WEB_MAP["(#睡觉)"] = CoreUiR.drawable.image_emoticon29
        EMOTICON_CLASSIC_WEB_MAP["(#太开心)"] = CoreUiR.drawable.image_emoticon24
        EMOTICON_CLASSIC_WEB_MAP["(#吐)"] = CoreUiR.drawable.image_emoticon17
        EMOTICON_CLASSIC_WEB_MAP["(#委屈)"] = CoreUiR.drawable.image_emoticon19
        EMOTICON_CLASSIC_WEB_MAP["(#笑眼)"] = CoreUiR.drawable.image_emoticon22
        EMOTICON_CLASSIC_WEB_MAP["(#咦)"] = CoreUiR.drawable.image_emoticon18
        EMOTICON_CLASSIC_WEB_MAP["(#阴险)"] = CoreUiR.drawable.image_emoticon16
        EMOTICON_CLASSIC_WEB_MAP["(#疑问)"] = CoreUiR.drawable.image_emoticon15
        EMOTICON_CLASSIC_WEB_MAP["(#真棒)"] = CoreUiR.drawable.image_emoticon13
        EMOTICON_EMOJI_WEB_MAP["(#爱心)"] = CoreUiR.drawable.image_emoticon34
        EMOTICON_EMOJI_WEB_MAP["(#心碎)"] = CoreUiR.drawable.image_emoticon35
        EMOTICON_EMOJI_WEB_MAP["(#玫瑰)"] = CoreUiR.drawable.image_emoticon36
        EMOTICON_EMOJI_WEB_MAP["(#礼物)"] = CoreUiR.drawable.image_emoticon37
        EMOTICON_EMOJI_WEB_MAP["(#彩虹)"] = CoreUiR.drawable.image_emoticon38
        EMOTICON_EMOJI_WEB_MAP["(#星星月亮)"] = CoreUiR.drawable.image_emoticon39
        EMOTICON_EMOJI_WEB_MAP["(#太阳)"] = CoreUiR.drawable.image_emoticon40
        EMOTICON_EMOJI_WEB_MAP["(#钱币)"] = CoreUiR.drawable.image_emoticon41
        EMOTICON_EMOJI_WEB_MAP["(#灯泡)"] = CoreUiR.drawable.image_emoticon42
        EMOTICON_EMOJI_WEB_MAP["(#茶杯)"] = CoreUiR.drawable.image_emoticon43
        EMOTICON_EMOJI_WEB_MAP["(#蛋糕)"] = CoreUiR.drawable.image_emoticon44
        EMOTICON_EMOJI_WEB_MAP["(#音乐)"] = CoreUiR.drawable.image_emoticon45
        EMOTICON_EMOJI_WEB_MAP["(#haha)"] = CoreUiR.drawable.image_emoticon46
        EMOTICON_EMOJI_WEB_MAP["(#胜利)"] = CoreUiR.drawable.image_emoticon47
        EMOTICON_EMOJI_WEB_MAP["(#大拇指)"] = CoreUiR.drawable.image_emoticon48
        EMOTICON_EMOJI_WEB_MAP["(#弱)"] = CoreUiR.drawable.image_emoticon49
        EMOTICON_EMOJI_WEB_MAP["(#OK)"] = CoreUiR.drawable.image_emoticon50
        EMOTICON_ALL_WEB_MAP.putAll(EMOTICON_CLASSIC_WEB_MAP)
        EMOTICON_ALL_WEB_MAP.putAll(EMOTICON_EMOJI_WEB_MAP)
    }

    @RegExp
    fun getRegex(type: Int): String {
        when (type) {
            EMOTICON_ALL_TYPE, EMOTICON_CLASSIC_TYPE, EMOTICON_EMOJI_TYPE -> return REGEX
            EMOTICON_ALL_WEB_TYPE, EMOTICON_CLASSIC_WEB_TYPE, EMOTICON_EMOJI_WEB_TYPE -> return REGEX_WEB
        }
        return REGEX
    }

    @JvmStatic
    @DrawableRes
    fun getImgByName(EmoticonType: Int, imgName: String): Int {
        var integer: Int? = null
        when (EmoticonType) {
            EMOTICON_ALL_WEB_TYPE -> integer = EMOTICON_ALL_WEB_MAP[imgName]
            EMOTICON_CLASSIC_WEB_TYPE -> integer = EMOTICON_CLASSIC_WEB_MAP[imgName]
            EMOTICON_EMOJI_WEB_TYPE -> integer = EMOTICON_EMOJI_WEB_MAP[imgName]
            else -> {}
        }
        return integer ?: -1
    }

    @JvmStatic
    fun getEmojiMap(emoticonType: Int): Map<String, Int> {
        return when (emoticonType) {
            EMOTICON_ALL_WEB_TYPE -> EMOTICON_ALL_WEB_MAP
            EMOTICON_CLASSIC_WEB_TYPE -> EMOTICON_CLASSIC_WEB_MAP
            EMOTICON_EMOJI_WEB_TYPE -> EMOTICON_EMOJI_WEB_MAP
            else -> EMPTY_MAP
        }
    }

    @OptIn(ExperimentalTextApi::class)
    val String.emoticonString: AnnotatedString
        get() {
            val regexPattern = Pattern.compile(getRegex(EMOTICON_ALL_TYPE))
            val matcher = regexPattern.matcher(this)
            return buildAnnotatedString {
                withAnnotation("Emoticon", "true") {
                    append(this@emoticonString)
                }
                while (matcher.find()) {
                    val start = matcher.start()
                    val end = matcher.end()
                    val emoticonName = matcher.group(1)
                    if (emoticonName != null) {
                        addStringAnnotation(
                            INLINE_CONTENT_TAG,
                            "Emoticon#${EmoticonManager.getEmoticonIdByName(emoticonName)}",
                            start,
                            end,
                        )
                    }
                }
            }
        }

    @OptIn(ExperimentalTextApi::class)
    val AnnotatedString.emoticonString: AnnotatedString
        get() {
            if (hasStringAnnotations("Emoticon", 0, length)) {
                return this
            }
            val regexPattern = Pattern.compile(getRegex(EMOTICON_ALL_TYPE))
            val matcher = regexPattern.matcher(this.text)
            return buildAnnotatedString {
                withAnnotation("Emoticon", "true") {
                    append(this@emoticonString)
                }
                while (matcher.find()) {
                    val start = matcher.start()
                    val end = matcher.end()
                    val emoticonName = matcher.group(1)
                    if (emoticonName != null) {
                        addStringAnnotation(
                            INLINE_CONTENT_TAG,
                            "Emoticon#${EmoticonManager.getEmoticonIdByName(emoticonName)}",
                            start,
                            end,
                        )
                    }
                }
            }
        }
}