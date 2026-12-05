package com.huanchengfly.tieba.post.widgets

import android.content.Context
import android.content.Intent
import android.appwidget.AppWidgetManager
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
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
import androidx.glance.LocalSize
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.huanchengfly.tieba.post.MainActivityV2
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * vivo OriginOS 兼容的话题榜静态网格：无网络阻塞、无 RemoteViews 滚动列表。
 * 首帧读缓存立即上屏；绑定成功后再由 [HotTopicWidgetRefresher] 异步拉新并 updateContent。
 */
abstract class HotTopicWidgetBase internal constructor(
    private val previewTopics: List<HotTopicWidgetTopic>,
    private val previewWideLayout: Boolean,
) : GlanceAppWidget() {

    // Exact 是修“任意拉伸后仍空白”的关键：Responsive 只为槽位尺寸生成版式，
    // 拉高后 launcher 可能继续复用 150dp 版式；Exact 的 LocalSize 是当前真实尺寸。
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        val cache = appHotTopicWidgetRepository(appContext).load()
            ?: HotTopicWidgetCache(topics = emptyList(), updatedAt = 0L)
        val updatedAtLabel = cache.topics.takeIf { it.isNotEmpty() }
            ?.let { formatUpdatedAt(cache.updatedAt) }
        // Glance composition 不提供 Compose UI 的 LocalOwner/LocalDensity；
        // 字体缩放必须在 provideContent 外从 Android resources 读取。
        val fontScale = appContext.resources.configuration.fontScale
        // 启动异步刷新但不等待：为 launcher 绑定保留首帧时间；刷新成功后另发 update。
        HotTopicWidgetRefresher.refreshAfterFirstFrame(appContext)

        provideContent {
            val widthClass = HotTopicWidthSizeClass.fromWidth(LocalSize.current.width)
            val textLineHeight = (16.dp * fontScale) + 1.dp
            val headerHeight = maxOf(18.dp, (18.dp * fontScale) + 1.dp)
            // 行距 6dp 由行内 padding 表达，容量估算沿用「行高 + 行距」口径。
            val rowCount = hotTopicRowCount(
                widgetHeight = LocalSize.current.height,
                rowHeight = textLineHeight,
                maxCount = cache.topics.size,
                headerHeight = headerHeight,
            )
            HotTopicWidgetContent(
                context = context,
                topics = cache.displayLimit(rowCount),
                updatedAt = updatedAtLabel,
                openAction = openAction(context),
                wideLayout = widthClass >= HotTopicWidthSizeClass.Expanded,
            )
        }
    }

    /**
     * Android 12+ 选择器走这张固定图。不读缓存、不联网，因此任何设备都能百分百出预览；
     * Android 12 以下继续由 provider XML 的 previewLayout 兜底。
     */
    override suspend fun providePreview(context: Context, appWidgetId: Int) {
        provideContent {
            HotTopicWidgetContent(
                context = context,
                topics = previewTopics,
                updatedAt = PREVIEW_TIME_LABEL,
                openAction = null,
                wideLayout = previewWideLayout,
            )
        }
    }

    private fun openAction(context: Context): Action =
        actionStartActivity(hotPageIntent(context))

    companion object {
        internal const val PREVIEW_TIME_LABEL = "12:00"
    }
}

class HotTopicWidget : HotTopicWidgetBase(HotTopicWidgetPreview.narrowTopics(), previewWideLayout = false) {
}

abstract class HotTopicWidgetReceiverBase : GlanceAppWidgetReceiver() {

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        // Glance 1.2 的 super 会带着 newOptions 走内部 resize。
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        // vivo OriginOS 可能在异步 resize 事件上丢帧；再按当前 options 强制 update 一次。
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                runCatching {
                    val appContext = context.applicationContext
                    val glanceId = GlanceAppWidgetManager(appContext).getGlanceIdBy(appWidgetId)
                    glanceAppWidget.update(appContext, glanceId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class HotTopicWidgetReceiver : HotTopicWidgetReceiverBase() {
    override val glanceAppWidget: GlanceAppWidget = HotTopicWidget()
}

class HotTopicWidgetWide : HotTopicWidgetBase(HotTopicWidgetPreview.wideTopics(), previewWideLayout = true) {
}

class HotTopicWidgetWideReceiver : HotTopicWidgetReceiverBase() {
    override val glanceAppWidget: GlanceAppWidget = HotTopicWidgetWide()
}

internal object HotTopicWidgetRefresher {

    const val MAX_TOPIC_COUNT = 30
    const val refreshInterval = 45 * 60 * 1000L

    private const val FIRST_FRAME_DELAY_MS = 750L
    private val refreshScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAfterFirstFrame(context: Context) {
        val appContext = context.applicationContext
        refreshScope.launch {
            delay(FIRST_FRAME_DELAY_MS)
            refreshNow(appContext, force = false)
        }
    }

    suspend fun refreshNow(context: Context, force: Boolean): Boolean {
        val repository = appHotTopicWidgetRepository(context.applicationContext)
        val shouldFetch = force || repository.refreshNeeded(
            maxCount = MAX_TOPIC_COUNT,
            intervalMillis = refreshInterval,
        )
        if (!shouldFetch) return true
        repository.fetch(maxCount = MAX_TOPIC_COUNT) ?: return false
        HotTopicWidgetUpdater.updateAll(context)
        return true
    }
}

internal object HotTopicWidgetUpdater {

    suspend fun updateAll(context: Context) {
        val appContext = context.applicationContext
        val manager = GlanceAppWidgetManager(appContext)
        runCatching {
            manager.getGlanceIds(HotTopicWidget::class.java).forEach { id ->
                HotTopicWidget().update(appContext, id)
            }
        }
        runCatching {
            manager.getGlanceIds(HotTopicWidgetWide::class.java).forEach { id ->
                HotTopicWidgetWide().update(appContext, id)
            }
        }
    }
}

internal fun hotPageIntent(context: Context): Intent =
    Intent(context, MainActivityV2::class.java).apply {
        action = Intent.ACTION_VIEW
        data = "tblite://hot_page".toUri()
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }

internal fun topicIntent(context: Context, topic: HotTopicWidgetTopic): Intent =
    when {
        topic.threadId != 0L -> Intent(
            Intent.ACTION_VIEW,
            "com.baidu.tieba://unidispatch/pb?tid=${topic.threadId}".toUri(),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        topic.topicId != 0L -> Intent(
            Intent.ACTION_VIEW,
            "tblite://topic?topicId=${topic.topicId}&topicName=${java.net.URLEncoder.encode(topic.name, "UTF-8")}".toUri(),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        else -> hotPageIntent(context)
    }

internal enum class HotTopicWidthSizeClass {
    Compact,
    Medium,
    Expanded;

    companion object {
        fun fromWidth(width: androidx.compose.ui.unit.Dp): HotTopicWidthSizeClass = when {
            width < 230.dp -> Compact
            width < 300.dp -> Medium
            else -> Expanded
        }
    }
}

/**
 * 用真实 widget 高度估算可容纳行数。行高按一行文本 + 行间距估算；`defaultWeight`
 * 会把这些行均分剩余空间，因此宁可保守少算，也不能让估算偏大导致溢出。
 */
internal fun hotTopicRowCount(
    widgetHeight: Dp,
    rowHeight: Dp,
    maxCount: Int,
    headerHeight: Dp = 18.dp,
    rowSpacing: Dp = 6.dp,
    verticalPadding: Dp = 16.dp,
): Int {
    val availableHeight = widgetHeight - headerHeight - 5.dp - verticalPadding
    if (availableHeight <= 0.dp || maxCount <= 0 || rowHeight <= 0.dp) return 0
    val capacity = ((availableHeight + rowSpacing) / (rowHeight + rowSpacing)).toInt()
    return capacity.coerceIn(0, maxCount)
}

/** 缓存只保存时间戳，展示文本在渲染时按设备时区生成。 */
internal fun formatUpdatedAt(
    updatedAt: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String = java.time.Instant.ofEpochMilli(updatedAt)
    .atZone(zone)
    .format(DateTimeFormatter.ofPattern("HH:mm", locale))

@Composable
internal fun HotTopicWidgetContent(
    context: Context,
    topics: List<HotTopicWidgetTopic>,
    updatedAt: String?,
    openAction: Action?,
    wideLayout: Boolean,
) {
    GlanceTheme {
        Column(
            modifier = (if (openAction == null) {
                GlanceModifier.fillMaxSize()
            } else {
                GlanceModifier.fillMaxSize().clickable(openAction)
            })
                .background(GlanceTheme.colors.surface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier.size(18.dp)
                        .background(ColorProvider(FlameBadgeColor))
                        .cornerRadius(5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_hot),
                        contentDescription = null,
                        modifier = GlanceModifier.size(12.dp),
                        colorFilter = ColorFilter.tint(ColorProvider(Color.White)),
                    )
                }
                Spacer(modifier = GlanceModifier.width(5.dp))
                Text(
                    text = context.getString(R.string.hot_topic_rank),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                )
                Text(
                    text = updatedAt ?: "",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 10.sp,
                    ),
                    maxLines = 1,
                )
            }

            Spacer(modifier = GlanceModifier.height(5.dp))

            if (topics.isEmpty()) {
                Box(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = context.getString(R.string.widget_load_fail),
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 12.sp,
                        ),
                    )
                }
            } else {
                if (wideLayout) {
                    val rowsPerColumn = (topics.size + 1) / 2
                    val columns = topics.chunked(rowsPerColumn)
                    Row(
                        modifier = GlanceModifier.fillMaxWidth()
                            .defaultWeight(),
                    ) {
                        columns.forEachIndexed { columnIndex, columnTopics ->
                            if (columnIndex > 0) {
                                Spacer(modifier = GlanceModifier.width(10.dp))
                            }
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                // Glance 每个容器的直接子元素上限是 10；拉伸后单列可能超过 10 行，
                                // 因此把行再按 10 个一组分成嵌套 Column，行距用行内 padding 表达。
                                columnTopics.chunked(MAX_ROWS_PER_COLUMN)
                                    .forEachIndexed { chunkIndex, chunkTopics ->
                                        Column(modifier = GlanceModifier.defaultWeight()) {
                                            chunkTopics.forEachIndexed { index, topic ->
                                                TopicRow(
                                                    topic = topic,
                                                    rank = columnIndex * rowsPerColumn +
                                                        chunkIndex * MAX_ROWS_PER_COLUMN + index + 1,
                                                    modifier = GlanceModifier.defaultWeight(),
                                                    action = actionStartActivity(topicIntent(context, topic)),
                                                )
                                            }
                                        }
                                    }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = GlanceModifier.fillMaxWidth()
                            .defaultWeight(),
                    ) {
                        // 同上：拉伸后行数可超过 Glance 单容器 10 子元素上限，分组嵌套。
                        topics.chunked(MAX_ROWS_PER_COLUMN)
                            .forEachIndexed { chunkIndex, chunkTopics ->
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    chunkTopics.forEachIndexed { index, topic ->
                                        TopicRow(
                                            topic = topic,
                                            rank = chunkIndex * MAX_ROWS_PER_COLUMN + index + 1,
                                            modifier = GlanceModifier.defaultWeight(),
                                            action = actionStartActivity(topicIntent(context, topic)),
                                        )
                                    }
                                }
                            }
                    }
                }
            }
        }
    }
}

/**
 * Glance 约束：单个 Column/Row 容器的直接子元素不能超过 10 个。
 * 行列表按该上限分组嵌套，行距折入行内 padding（上下各 3dp），
 * 拉伸后也能自然裁切展示（最多 30 条）。
 */
internal const val MAX_ROWS_PER_COLUMN = 10

@Composable
private fun TopicRow(
    topic: HotTopicWidgetTopic,
    rank: Int,
    modifier: GlanceModifier,
    action: Action,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clickable(action),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = rank.toString(),
            style = TextStyle(
                color = rankColor(rank),
                fontSize = 12.sp,
                fontWeight = if (rank <= 3) FontWeight.Bold else FontWeight.Medium,
            ),
            maxLines = 1,
            modifier = GlanceModifier.width(15.dp),
        )
        Spacer(modifier = GlanceModifier.width(5.dp))
        Text(
            text = topic.name,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        Spacer(modifier = GlanceModifier.width(5.dp))
        Text(
            text = topic.discussNum.getShortNumString(),
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 10.sp,
            ),
            maxLines = 1,
        )
    }
}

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
