package com.huanchengfly.tieba.post.widgets

/**
 * 选择器预览固定样本。预览绝不能联网；固定顺序保证 vivo/系统选择器
 * 每次都能以同一张稳定榜单渲染成功。
 */
internal object HotTopicWidgetPreview {

    val SAMPLE_TOPICS: List<HotTopicWidgetTopic> = listOf(
        HotTopicWidgetTopic("今日热议榜单", 12_345L, 100_001L, 900_001L),
        HotTopicWidgetTopic("技术圈热点", 8_567L, 100_002L, 900_002L),
        HotTopicWidgetTopic("影视综合讨论", 6_421L, 100_003L, 900_003L),
        HotTopicWidgetTopic("数码新品观察", 5_210L, 100_004L, 900_004L),
        HotTopicWidgetTopic("游戏话题精选", 4_320L, 100_005L, 900_005L),
        HotTopicWidgetTopic("体育赛事讨论", 3_580L, 100_006L, 900_006L),
        HotTopicWidgetTopic("音乐分享现场", 2_904L, 100_007L, 900_007L),
        HotTopicWidgetTopic("生活经验交流", 2_331L, 100_008L, 900_008L),
    )

    fun narrowTopics(): List<HotTopicWidgetTopic> = SAMPLE_TOPICS.take(3)

    fun mediumTopics(): List<HotTopicWidgetTopic> = SAMPLE_TOPICS.take(5)

    fun wideTopics(): List<HotTopicWidgetTopic> = SAMPLE_TOPICS
}
