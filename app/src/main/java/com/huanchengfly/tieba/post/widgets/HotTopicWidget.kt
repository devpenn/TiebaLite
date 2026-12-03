package com.huanchengfly.tieba.post.widgets

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.core.net.toUri
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import kotlinx.coroutines.flow.first

/**
 * 桌面小组件：话题榜 Top5。
 * 每 30 分钟由系统自动更新，点击条目打开应用，点击标题栏刷新。
 */
class HotTopicWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val topics = fetchTopics(TOP_COUNT)
        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier.fillMaxSize().background(GlanceTheme.colors.background).padding(12.dp)
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().clickable(
                            actionRunCallback<RefreshHotTopicAction>()
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = context.getString(R.string.hot_topic_rank),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        Text(
                            text = context.getString(R.string.widget_refresh),
                            style = TextStyle(
                                color = GlanceTheme.colors.secondary,
                                fontSize = 12.sp
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    if (topics.isEmpty()) {
                        Column(
                            modifier = GlanceModifier.fillMaxSize().clickable(
                                actionRunCallback<RefreshHotTopicAction>()
                            ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = context.getString(R.string.widget_load_fail),
                                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp)
                            )
                        }
                    } else {
                        topics.forEach { topic ->
                            HotTopicItem(context, topic)
                            Spacer(modifier = GlanceModifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }

    companion object {
        internal const val TOP_COUNT = 5
    }
}

/**
 * 话题榜条目：threadId 非空深链帖子页；否则 topicId 非空深链话题详情页；都空才打开 app。
 */
internal data class WidgetTopic(
    val name: String,
    val discussNum: Long,
    val threadId: Long,
    val topicId: Long,
)

internal suspend fun fetchTopics(maxCount: Int): List<WidgetTopic> = runCatching {
    val data = TiebaApi.getInstance().topicListFlow().first().data_
    val fromBang = data?.topic_bang?.topic_list.orEmpty().map {
        WidgetTopic(it.topic_name, it.discuss_num, it.topic_tid, it.topic_id)
    }
    val fromList = data?.topic_list.orEmpty().map {
        WidgetTopic(it.topic_name, it.discuss_num, 0L, it.topic_id)
    }
    // 热榜主数据在 topic_list（全部带 topic_id，可跳话题页）；topic_bang 条目带 tid 时可直跳帖子
    if (fromList.isNotEmpty()) fromList else fromBang
}.getOrDefault(emptyList()).take(maxCount)

@Composable
internal fun HotTopicItem(context: Context, topic: WidgetTopic) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(actionStartActivity(topicIntent(context, topic)))
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = topic.name,
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        Text(
            text = context.getString(R.string.hot_num, topic.discussNum.getShortNumString()),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
            maxLines = 1
        )
    }
}

internal fun launchIntent(context: Context): Intent =
    context.packageManager.getLaunchIntentForPackage(context.packageName)
        ?: Intent().apply {
            setClassName(context, "com.huanchengfly.tieba.post.ui.activities.MainActivity")
        }

/** 帖子 id 走帖子页深链；否则话题 id 走话题详情页深链（tblite scheme）；都没有才打开 app */
internal fun topicIntent(context: Context, topic: WidgetTopic): Intent =
    when {
        topic.threadId != 0L -> Intent(
            Intent.ACTION_VIEW,
            "com.baidu.tieba://unidispatch/pb?tid=${topic.threadId}".toUri()
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        topic.topicId != 0L -> Intent(
            Intent.ACTION_VIEW,
            "tblite://topic?topicId=${topic.topicId}&topicName=${java.net.URLEncoder.encode(topic.name, "UTF-8")}".toUri()
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        else -> launchIntent(context)
    }


/**
 * 点击刷新：重新拉取话题榜并更新小组件。
 */
class RefreshHotTopicAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        HotTopicWidget().update(context, glanceId)
    }
}

class HotTopicWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HotTopicWidget()
}

/**
 * 宽版话题榜小组件：横向更宽，双列展示（每列 5 条，共 10 条），展示更多话题。
 */
class HotTopicWidgetWide : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val topics = fetchTopics(TOP_COUNT_WIDE)
        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier.fillMaxSize().background(GlanceTheme.colors.background).padding(12.dp)
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().clickable(
                            actionRunCallback<RefreshHotTopicAction>()
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = context.getString(R.string.hot_topic_rank),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        Text(
                            text = context.getString(R.string.widget_refresh),
                            style = TextStyle(
                                color = GlanceTheme.colors.secondary,
                                fontSize = 12.sp
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    if (topics.isEmpty()) {
                        Column(
                            modifier = GlanceModifier.fillMaxSize().clickable(
                                actionRunCallback<RefreshHotTopicAction>()
                            ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = context.getString(R.string.widget_load_fail),
                                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp)
                            )
                        }
                    } else {
                        // 双列：前半列 + 后半列
                        Row(modifier = GlanceModifier.fillMaxSize()) {
                            Column(
                                modifier = GlanceModifier.defaultWeight(),
                                verticalAlignment = Alignment.Top
                            ) {
                                topics.take(COLUMN_COUNT).forEach { topic ->
                                    HotTopicItem(context, topic)
                                    Spacer(modifier = GlanceModifier.height(4.dp))
                                }
                            }
                            Spacer(modifier = GlanceModifier.width(10.dp))
                            Column(
                                modifier = GlanceModifier.defaultWeight(),
                                verticalAlignment = Alignment.Top
                            ) {
                                topics.drop(COLUMN_COUNT).forEach { topic ->
                                    HotTopicItem(context, topic)
                                    Spacer(modifier = GlanceModifier.height(4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        internal const val TOP_COUNT_WIDE = 10
        internal const val COLUMN_COUNT = 5
    }
}

/**
 * 宽版小组件点击刷新。
 */
class RefreshHotTopicWideAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        HotTopicWidgetWide().update(context, glanceId)
    }
}

class HotTopicWidgetWideReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HotTopicWidgetWide()
}
