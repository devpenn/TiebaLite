package com.huanchengfly.tieba.post.ui.page.destinations

import com.huanchengfly.tieba.post.ui.page.forum.destinations.ForumDetailPageDestination as FeatureForumDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.forum.destinations.ForumPageDestination as FeatureForumPageDestination
import com.huanchengfly.tieba.post.ui.page.forum.destinations.ForumRuleDetailPageDestination as FeatureForumRuleDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.forum.destinations.ForumSearchPostPageDestination as FeatureForumSearchPostPageDestination

/**
 * 旧 app 单模块生成包路径的聚合兼容导出。
 * 只允许 :app 聚合层使用；feature 内跨域跳转必须继续走 RouteRuntime。
 */
val ForumDetailPageDestination = FeatureForumDetailPageDestination
val ForumPageDestination = FeatureForumPageDestination
val ForumRuleDetailPageDestination = FeatureForumRuleDetailPageDestination
val ForumSearchPostPageDestination = FeatureForumSearchPostPageDestination
