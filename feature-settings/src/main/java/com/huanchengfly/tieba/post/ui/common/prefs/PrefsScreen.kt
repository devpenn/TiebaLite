package com.huanchengfly.tieba.post.ui.common.prefs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.huanchengfly.tieba.post.ui.widgets.compose.Container

/**
 * 各 Pref 组件写入 DataStore 的入口（PrefsScreen 内容内可用）。
 */
val LocalPrefsDataStore: ProvidableCompositionLocal<DataStore<Preferences>> =
    staticCompositionLocalOf { error("LocalPrefsDataStore 只能在 PrefsScreen 内容中使用") }

/**
 * PrefsScreen 内单次收集的 DataStore 快照：全部 Pref 组件从这里读取各自的 key，
 * 避免每个组件各自收集整份 data 流（N 条 collector → 1 条）。
 * 首帧数据未加载完成时为 null，组件此时回落到各自默认值。
 */
val LocalPrefsSnapshot: ProvidableCompositionLocal<Preferences?> =
    compositionLocalOf { null }

/**
 * Main preference screen which holds [PrefsListItem]s
 *
 * @param dataStore DataStore which will be used to save all the preferences
 * @param modifier Modifier applied to the [LazyColumn] holding the list of Prefs
 *
 */
@Composable
fun PrefsScreen(
    dataStore: DataStore<Preferences>,
    modifier: Modifier = Modifier,
    dividerThickness: Dp = 1.dp, // 0 for no divider
    dividerIndent: Dp = 0.dp, // indents on both sides
    content: PrefsScope.() -> Unit
) {
    val prefsScope = PrefsScopeImpl().apply(content)
    // 整个设置页只收集一次 data 流；组件经 LocalPrefsSnapshot 读取
    val prefs by remember(dataStore) { dataStore.data }.collectAsState(initial = null)

    CompositionLocalProvider(
        LocalPrefsDataStore provides dataStore,
        LocalPrefsSnapshot provides prefs,
    ) {
        Container {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(modifier = modifier.fillMaxSize()) {
                    items(prefsScope.prefsItems.size) { index ->
                        prefsScope.getPrefsItem(index)()

                        if (dividerThickness != 0.dp
                            && index != prefsScope.prefsItems.size - 1
                            && !prefsScope.headerIndexes.contains(index)
                            && !prefsScope.headerIndexes.contains(index + 1)
                            && !prefsScope.footerIndexes.contains(index)
                        ) {
                            Divider(
                                thickness = dividerThickness,
                                indent = dividerIndent
                            )
                        }
                    }
                }
            }
        }
    }
}
