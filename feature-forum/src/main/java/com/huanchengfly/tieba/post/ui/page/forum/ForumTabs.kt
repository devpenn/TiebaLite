package com.huanchengfly.tieba.post.ui.page.forum

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.MaterialTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.ScrollableTabRow
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.feature.forum.R as FeatureForumR
import com.huanchengfly.tieba.post.api.models.protos.FrsTabInfo
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListUiEvent
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListUiEvent
import kotlinx.collections.immutable.toImmutableList
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.TabClickMenu
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun ForumTabs(
    pagerState: PagerState,
    currentPage: Int,
    coroutineScope: CoroutineScope,
    forumName: String,
    generalTabs: List<FrsTabInfo>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
                            val tabTextStyle = MaterialTheme.typography.button.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 0.sp
                            )

                            ScrollableTabRow(
                                selectedTabIndex = currentPage,
                                indicator = { tabPositions ->
                                    PagerTabIndicator(
                                        pagerState = pagerState,
                                        tabPositions = tabPositions
                                    )
                                },
                                divider = {},
                                backgroundColor = Color.Transparent,
                                contentColor = ExtendedTheme.colors.primary,
                                edgePadding = 0.dp,
                                modifier = modifier
                                    .wrapContentWidth(align = Alignment.Start)
                            ) {
                                var currentSortType by remember {
                                    mutableIntStateOf(
                                        getSortType(
                                            context,
                                            forumName
                                        )
                                    )
                                }
                                TabClickMenu(
                                    selected = currentPage == 0,
                                    onClick = {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(0)
                                        }
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(id = FeatureForumR.string.tab_forum_latest),
                                            style = tabTextStyle
                                        )
                                    },
                                    menuContent = {
                                        ListSinglePicker(
                                            itemTitles = persistentListOf(
                                                stringResource(id = CoreUiR.string.title_sort_by_reply),
                                                stringResource(id = CoreUiR.string.title_sort_by_send)
                                            ),
                                            itemValues = persistentListOf(0, 1),
                                            selectedPosition = currentSortType,
                                            onItemSelected = { _, _, value, changed ->
                                                if (changed) {
                                                    currentSortType = value
                                                    coroutineScope.launch {
                                                        setSortType(context, forumName, value)
                                                        emitGlobalEvent(
                                                            ForumThreadListUiEvent.Refresh(
                                                                currentPage == 1,
                                                                value
                                                            )
                                                        )
                                                    }
                                                }
                                                dismiss()
                                            }
                                        )
                                    },
                                    selectedContentColor = ExtendedTheme.colors.primary,
                                    unselectedContentColor = ExtendedTheme.colors.textSecondary
                                )
                                Tab(
                                    selected = currentPage == 1,
                                    onClick = {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(1)
                                        }
                                    },
                                    selectedContentColor = ExtendedTheme.colors.primary,
                                    unselectedContentColor = ExtendedTheme.colors.textSecondary
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        Text(
                                            text = stringResource(id = FeatureForumR.string.tab_forum_good),
                                            style = tabTextStyle
                                        )
                                    }
                                }
                                generalTabs.forEach { tab ->
                                    val tabIndex = 2 + generalTabs.indexOf(tab)
                                    var currentSortIndex by remember(tab.tabId) {
                                        mutableIntStateOf(0)
                                    }
                                    if (tab.sort_menu.isNotEmpty()) {
                                        TabClickMenu(
                                            selected = currentPage == tabIndex,
                                            onClick = {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(tabIndex)
                                                }
                                            },
                                            text = {
                                                Text(
                                                    text = tab.tabName,
                                                    style = tabTextStyle
                                                )
                                            },
                                            menuContent = {
                                                ListSinglePicker(
                                                    itemTitles = tab.sort_menu.map { it.text }.toImmutableList(),
                                                    itemValues = tab.sort_menu.map { it.source_id }.toImmutableList(),
                                                    selectedPosition = currentSortIndex,
                                                    onItemSelected = { position, _, value, changed ->
                                                        if (changed) {
                                                            currentSortIndex = position
                                                            coroutineScope.launch {
                                                                emitGlobalEvent(GeneralTabListUiEvent.Refresh(sortType = value))
                                                            }
                                                        }
                                                        dismiss()
                                                    }
                                                )
                                            },
                                            selectedContentColor = ExtendedTheme.colors.primary,
                                            unselectedContentColor = ExtendedTheme.colors.textSecondary
                                        )
                                    } else {
                                        Tab(
                                            selected = currentPage == tabIndex,
                                            onClick = {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(tabIndex)
                                                }
                                            },
                                            selectedContentColor = ExtendedTheme.colors.primary,
                                            unselectedContentColor = ExtendedTheme.colors.textSecondary
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .padding(horizontal = 16.dp)
                                            ) {
                                                Text(
                                                    text = tab.tabName,
                                                    style = tabTextStyle
                                                )
                                            }
                                        }
                                    }
                                }
                            }

}
