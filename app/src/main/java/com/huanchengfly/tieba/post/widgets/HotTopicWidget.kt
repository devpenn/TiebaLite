package com.huanchengfly.tieba.post.widgets

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.core.net.toUri
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalState
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 桌面小组件：话题榜。
 *
 * 数据存 Glance 状态（[WidgetState]）：渲染只读状态，点击「刷新」→ 置刷新态（按钮转
 * 「刷新中」）→ 拉新数据落库 → 组合自动重组出新内容与更新时间；30 分钟系统周期更新
 * 时数据过期则后台拉新。点击条目打开对应页面，点击「刷新」胶囊按钮刷新。
 */
abstract class HotTopicWidgetBase : GlanceAppWidget() {

    /** 展示条数上限（窄版单列 / 宽版双列） */
    protected abstract val topCount: Int

    /** 头部「刷新」胶囊绑定的 Action */
    protected abstract val refreshAction: Action

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = runCatching { getAppWidgetState<Preferences>(context, id) }
            .getOrDefault(emptyPreferences())
        val refreshing = prefs[WidgetState.Refreshing] ?: false
        var topics = parseTopics(prefs[WidgetState.Topics])
        var lastUpdate = prefs[WidgetState.LastUpdate]
        var lastAt = prefs[WidgetState.LastUpdateAt] ?: 0L
        // 首次放置/缓存丢失：先取数再上屏（官方建议 provideContent 前完成初始加载）
        if (topics.isEmpty() && !refreshing) {
            fetchTopics(topCount).takeIf { it.isNotEmpty() }?.let { fresh ->
                topics = fresh
                lastUpdate = currentHm()
                lastAt = System.currentTimeMillis()
                saveTopics(context, id, fresh, lastAt, refreshing = false)
            }
        }
        provideContent {
            // 组合内观察 Glance 状态：刷新落库后自动重组出新内容（provideContent 后组合存活 ~45s）
            val st = LocalState.current as? Preferences ?: prefs
            WidgetContent(
                context = context,
                topics = parseTopics(st[WidgetState.Topics]).ifEmpty { topics },
                lastUpdate = st[WidgetState.LastUpdate] ?: lastUpdate,
                refreshing = st[WidgetState.Refreshing] ?: refreshing,
                refreshAction = refreshAction,
                topCount = topCount,
                wide = topCount > HotTopicWidget.TOP_COUNT,
            )
        }
        // 上屏后：数据过期（含 30min 系统周期更新）则后台拉新落库，组合自动重组
        if (!refreshing && System.currentTimeMillis() - lastAt > REFRESH_INTERVAL_MS) {
            fetchTopics(topCount).takeIf { it.isNotEmpty() }?.let { fresh ->
                saveTopics(context, id, fresh, System.currentTimeMillis(), refreshing = false)
            }
        }
    }

    private suspend fun saveTopics(
        context: Context,
        id: GlanceId,
        topics: List<WidgetTopic>,
        atMillis: Long,
        refreshing: Boolean,
    ) {
        runCatching {
            updateAppWidgetState(context, id) { prefs ->
                prefs[WidgetState.Topics] = topics.toJson()
                prefs[WidgetState.LastUpdate] = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(atMillis))
                prefs[WidgetState.LastUpdateAt] = atMillis
                prefs[WidgetState.Refreshing] = refreshing
            }
        }
    }

    companion object {
        /** 数据保鲜期：略短于系统 30min 周期，留出边缘余量 */
        internal const val REFRESH_INTERVAL_MS = 25 * 60 * 1000L
    }
}

/** 小组件 Glance 状态键：缓存数据 + 展示时间戳 + 真实时间戳 + 刷新中标记 */
private object WidgetState {
    val Topics = stringPreferencesKey("hot_topics")
    val LastUpdate = stringPreferencesKey("hot_last_update")
    val LastUpdateAt = longPreferencesKey("hot_last_update_at")
    val Refreshing = booleanPreferencesKey("hot_refreshing")
}

internal fun List<WidgetTopic>.toJson(): String = JSONArray().apply {
    forEach {
        put(
            JSONObject()
                .put("n", it.name)
                .put("d", it.discussNum)
                .put("t", it.threadId)
                .put("i", it.topicId)
        )
    }
}.toString()

internal fun parseTopics(json: String?): List<WidgetTopic> = runCatching {
    val arr = JSONArray(json.orEmpty())
    (0 until arr.length()).map {
        arr.getJSONObject(it).let { o ->
            WidgetTopic(o.getString("n"), o.optLong("d"), o.optLong("t"), o.optLong("i"))
        }
    }
}.getOrDefault(emptyList())

private fun currentHm(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

@Composable
private fun WidgetContent(
    context: Context,
    topics: List<WidgetTopic>,
    lastUpdate: String?,
    refreshing: Boolean,
    refreshAction: Action,
    topCount: Int,
    wide: Boolean,
) {
    GlanceTheme {
        Column(
            modifier = GlanceModifier.fillMaxSize()
                .background(GlanceTheme.colors.background)
                .padding(12.dp)
        ) {
            WidgetHeader(context, refreshing, lastUpdate, refreshAction)
            Spacer(modifier = GlanceModifier.height(8.dp))
            val shown = topics.take(topCount)
            if (shown.isEmpty()) {
                Column(
                    modifier = GlanceModifier.fillMaxSize().clickable(refreshAction),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = context.getString(
                            if (refreshing) R.string.widget_refreshing else R.string.widget_load_fail
                        ),
                        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp)
                    )
                }
            } else if (wide) {
                // 双列：前半列 + 后半列
                Row(modifier = GlanceModifier.fillMaxSize()) {
                    Column(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.Top) {
                        shown.take(HotTopicWidgetWide.COLUMN_COUNT).forEach { topic ->
                            HotTopicItem(context, topic)
                            Spacer(modifier = GlanceModifier.height(4.dp))
                        }
                    }
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.Top) {
                        shown.drop(HotTopicWidgetWide.COLUMN_COUNT).forEach { topic ->
                            HotTopicItem(context, topic)
                            Spacer(modifier = GlanceModifier.height(4.dp))
                        }
                    }
                }
            } else {
                shown.forEach { topic ->
                    HotTopicItem(context, topic)
                    Spacer(modifier = GlanceModifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun WidgetHeader(
    context: Context,
    refreshing: Boolean,
    lastUpdate: String?,
    refreshAction: Action,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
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
        lastUpdate?.let {
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = context.getString(R.string.widget_updated_at, it),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.defaultWeight())
        // 刷新胶囊按钮：点击区域只覆盖按钮本身（此前整行可点易误触），刷新中文字变化给可见反馈
        Row(
            modifier = GlanceModifier.clickable(refreshAction)
                .background(GlanceTheme.colors.secondaryContainer)
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .cornerRadius(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_refresh),
                contentDescription = context.getString(R.string.widget_refresh),
                modifier = GlanceModifier.size(12.dp),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
                text = context.getString(
                    if (refreshing) R.string.widget_refreshing else R.string.widget_refresh
                ),
                style = TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 11.sp
                ),
                maxLines = 1
            )
        }
    }
}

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
    // 标题独占整行、热度换行小字：单行布局时热度挤占横向空间，长话题只能显示 ~7 字
    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(actionStartActivity(topicIntent(context, topic)))
            .padding(vertical = 3.dp),
    ) {
        Text(
            text = topic.name,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            modifier = GlanceModifier.fillMaxWidth()
        )
        Spacer(modifier = GlanceModifier.height(1.dp))
        Text(
            text = context.getString(R.string.hot_num, topic.discussNum.getShortNumString()),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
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
 * 「刷新」Action 基类：三步给出可见刷新反馈——
 * ① 置刷新态并立即上屏（旧数据保持展示，按钮转「刷新中」）
 * ② 拉新数据（失败保留旧缓存与时间戳）
 * ③ 落库并关刷新态（组合仍在存活窗口则自动重组；超窗兜底再 update 一次渲染终态）
 */
abstract class HotTopicRefreshAction : ActionCallback {

    protected abstract val widget: GlanceAppWidget

    protected abstract val topCount: Int

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        runCatching {
            updateAppWidgetState(context, glanceId) { it[WidgetState.Refreshing] = true }
            widget.update(context, glanceId)
        }
        val fresh = fetchTopics(topCount)
        runCatching {
            updateAppWidgetState(context, glanceId) { prefs ->
                if (fresh.isNotEmpty()) {
                    prefs[WidgetState.Topics] = fresh.toJson()
                    prefs[WidgetState.LastUpdate] = currentHm()
                    prefs[WidgetState.LastUpdateAt] = System.currentTimeMillis()
                }
                prefs[WidgetState.Refreshing] = false
            }
        }
        runCatching { widget.update(context, glanceId) }
    }
}

class HotTopicWidget : HotTopicWidgetBase() {
    override val topCount: Int get() = TOP_COUNT
    override val refreshAction: Action get() = actionRunCallback<RefreshHotTopicAction>()

    companion object {
        internal const val TOP_COUNT = 5
    }
}

class RefreshHotTopicAction : HotTopicRefreshAction() {
    override val widget: GlanceAppWidget get() = HotTopicWidget()
    override val topCount: Int get() = HotTopicWidget.TOP_COUNT
}

class HotTopicWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HotTopicWidget()
}

/**
 * 宽版话题榜小组件：横向更宽，双列展示（每列 5 条，共 10 条），展示更多话题。
 */
class HotTopicWidgetWide : HotTopicWidgetBase() {
    override val topCount: Int get() = TOP_COUNT_WIDE
    override val refreshAction: Action get() = actionRunCallback<RefreshHotTopicWideAction>()

    companion object {
        internal const val TOP_COUNT_WIDE = 10
        internal const val COLUMN_COUNT = 5
    }
}

class RefreshHotTopicWideAction : HotTopicRefreshAction() {
    override val widget: GlanceAppWidget get() = HotTopicWidgetWide()
    override val topCount: Int get() = HotTopicWidgetWide.TOP_COUNT_WIDE
}

class HotTopicWidgetWideReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HotTopicWidgetWide()
}
