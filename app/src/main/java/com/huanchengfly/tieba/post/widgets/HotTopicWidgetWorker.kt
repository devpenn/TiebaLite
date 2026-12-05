package com.huanchengfly.tieba.post.widgets

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/**
 * 兜底刷新器：App 打开时立即拉一次，之后交给系统 45 分钟周期任务。
 * 周期刷新只检查缓存时效，避免与 widget 自身惰性刷新重复请求。
 */
class HotTopicWidgetWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val success = HotTopicWidgetRefresher.refreshNow(
            applicationContext,
            force = inputData.getBoolean(KEY_FORCE, false),
        )
        return if (success) Result.success() else Result.retry()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "hot-topic-widget-periodic-refresh"
        private const val ONE_TIME_WORK_NAME = "hot-topic-widget-open-refresh"
        private const val KEY_FORCE = "force"
        private const val OPEN_REFRESH_DELAY_SECONDS = 2L

        fun schedule(context: Context) {
            val appContext = context.applicationContext
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<HotTopicWidgetWorker>(45, TimeUnit.MINUTES)
                    .setConstraints(
                        Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build()
                    )
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
                    .build(),
            )
        }

        fun refreshOnAppOpen(context: Context) {
            val appContext = context.applicationContext
            WorkManager.getInstance(appContext).enqueueUniqueWork(
                ONE_TIME_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<HotTopicWidgetWorker>()
                    .setInitialDelay(OPEN_REFRESH_DELAY_SECONDS, TimeUnit.SECONDS)
                    .setConstraints(
                        Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build()
                    )
                    .setInputData(workDataOf(KEY_FORCE to true))
                    .build(),
            )
        }
    }
}
