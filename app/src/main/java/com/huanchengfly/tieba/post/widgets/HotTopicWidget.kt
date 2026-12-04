package com.huanchengfly.tieba.post.widgets

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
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
import androidx.glance.unit.ColorProvider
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
 * 桌面小组件：话题榜（惰性列表版）。
 *
 * 列表用 [LazyColumn]（底层 RemoteViews ListView）：行数由 launcher 在真实布局时
 * 现场决定——放多少条完全放得下多少条，超出部分可滚动浏览。
 * 不依赖 launcher 上报组件尺寸（部分 launcher 拖拽调整大小后并不更新
 * AppWidget options，导致 [androidx.glance.LocalSize] 拿到的始终是绑定时最小尺寸，
 * 基于尺寸换算行数的方案在这些设备上必然裁字或留白）。
 *
 * 数据存 Glance 状态（[WidgetState]）：渲染只读状态，点击「刷新」→ 置刷新态（按钮转
 * 「刷新中」）→ 拉新数据落库 → 组合自动重组出新内容与更新时间；30 分钟系统周期更新
 * 时数据过期则后台拉新。点击条目打开对应页面，点击「刷新」胶囊按钮刷新。
 */
abstract class HotTopicWidgetBase : GlanceAppWidget() {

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
            fetchTopics(POOL_SIZE).takeIf { it.isNotEmpty() }?.let { fresh ->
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
            )
        }
        // 上屏后：数据过期（含 30min 系统周期更新）则后台拉新落库，组合自动重组
        if (!refreshing && System.currentTimeMillis() - lastAt > REFRESH_INTERVAL_MS) {
            fetchTopics(POOL_SIZE).takeIf { it.isNotEmpty() }?.let { fresh ->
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

        /** 缓存池条数：列表可滚动，条数只决定能往下翻多少 */
        internal const val POOL_SIZE = 30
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
) {
    GlanceTheme {
        Column(
            modifier = GlanceModifier.fillMaxSize()
                .background(GlanceTheme.colors.background)
                .padding(12.dp)
        ) {
            WidgetHeader(context, refreshing, lastUpdate, refreshAction)
            Spacer(modifier = GlanceModifier.height(8.dp))
            if (topics.isEmpty()) {
                EmptyState(context, refreshing, refreshAction)
            } else {
                TopicList(context, topics)
            }
        }
    }
}

/** 头部：火焰徽标（视觉锚点）+ 标题 + 更新时间 + 「刷新」胶囊按钮 */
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
        Box(
            modifier = GlanceModifier.size(20.dp)
                .background(ColorProvider(FlameBadgeColor))
                .cornerRadius(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_hot),
                contentDescription = null,
                modifier = GlanceModifier.size(14.dp),
                colorFilter = ColorFilter.tint(ColorProvider(Color.White)),
            )
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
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
        // 刷新胶囊按钮：点击区域只覆盖按钮本身（整行可点易误触），刷新中文字变化给可见反馈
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

/** 空态/失败态：居中提示，整块可点触发刷新 */
@Composable
private fun EmptyState(context: Context, refreshing: Boolean, refreshAction: Action) {
    Column(
        modifier = GlanceModifier.fillMaxSize().clickable(refreshAction),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_hot),
            contentDescription = null,
            modifier = GlanceModifier.size(20.dp),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = context.getString(
                if (refreshing) R.string.widget_refreshing else R.string.widget_load_fail
            ),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp)
        )
    }
}

/**
 * 榜单主体：惰性列表（RemoteViews ListView）。行数与实际高度的对齐交给 launcher，
 * 放不下的条目通过滚动查看；itemId 用帖子/话题 id 保证稳定复用。
 */
@Composable
private fun TopicList(context: Context, topics: List<WidgetTopic>) {
    LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
        itemsIndexed(
            topics,
            itemId = { _, topic -> itemIdOf(topic) },
        ) { index, topic ->
            HotTopicItem(context, topic, rank = index + 1)
        }
    }
}

/** RemoteViews 列表项要求稳定唯一的 itemId；帖子/话题 id 均缺失时回退话题名 hash */
private fun itemIdOf(topic: WidgetTopic): Long {
    val ids = topic.threadId xor topic.topicId
    return if (ids != 0L) ids else topic.name.hashCode().toLong()
}

internal data class WidgetTopic(
    val name: String,
    val discussNum: Long,
    val threadId: Long,
    val topicId: Long,
)

/** 热榜惯例：前三名序号用暖色（红/橙/琥珀）加粗，其余弱化为次级文本色 */
@Composable
private fun rankColor(rank: Int): ColorProvider =
    when (rank) {
        1 -> ColorProvider(RankFirstColor)
        2 -> ColorProvider(RankSecondColor)
        3 -> ColorProvider(RankThirdColor)
        else -> GlanceTheme.colors.onSurfaceVariant
    }

private val RankFirstColor = Color(0xFFFE2D46)
private val RankSecondColor = Color(0xFFFF6600)
private val RankThirdColor = Color(0xFFFAA90E)
private val FlameBadgeColor = Color(0xFFFF5722)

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

/**
 * 单条目：排名序号固定宽度对齐 + 标题一行占满剩余宽度 + 热度右对齐同行小字
 * （单列全宽布局下横空间充裕，热度与标题同行可少占一行高度，列表同屏可见更多条目）
 */
@Composable
internal fun HotTopicItem(context: Context, topic: WidgetTopic, rank: Int) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(actionStartActivity(topicIntent(context, topic)))
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = rank.toString(),
            style = TextStyle(
                color = rankColor(rank),
                fontSize = 13.sp,
                fontWeight = if (rank <= 3) FontWeight.Bold else FontWeight.Medium
            ),
            maxLines = 1,
            modifier = GlanceModifier.width(18.dp)
        )
        Spacer(modifier = GlanceModifier.width(5.dp))
        Text(
            text = topic.name,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = topic.discussNum.getShortNumString(),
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

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        runCatching {
            updateAppWidgetState(context, glanceId) { it[WidgetState.Refreshing] = true }
            widget.update(context, glanceId)
        }
        val fresh = fetchTopics(HotTopicWidgetBase.POOL_SIZE)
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
    override val refreshAction: Action get() = actionRunCallback<RefreshHotTopicAction>()
}

class RefreshHotTopicAction : HotTopicRefreshAction() {
    override val widget: GlanceAppWidget get() = HotTopicWidget()
}

class HotTopicWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HotTopicWidget()
}

/**
 * 宽版话题榜小组件：与窄版共用同一套自适应布局，
 * 仅组件选择器里的默认尺寸（5×3）与预览不同，便于直接拖出一个更宽的初始形态。
 */
class HotTopicWidgetWide : HotTopicWidgetBase() {
    override val refreshAction: Action get() = actionRunCallback<RefreshHotTopicWideAction>()
}

class RefreshHotTopicWideAction : HotTopicRefreshAction() {
    override val widget: GlanceAppWidget get() = HotTopicWidgetWide()
}

class HotTopicWidgetWideReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HotTopicWidgetWide()
}
