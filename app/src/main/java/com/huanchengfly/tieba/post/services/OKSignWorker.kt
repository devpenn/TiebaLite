package com.huanchengfly.tieba.post.services

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE
import androidx.core.app.NotificationManagerCompat
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.SignResultBean
import com.huanchengfly.tieba.post.models.SignDataBean
import com.huanchengfly.tieba.post.pendingIntentFlagImmutable
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.ProgressListener
import com.huanchengfly.tieba.post.utils.SingleAccountSigner
import java.util.concurrent.TimeUnit

/**
 * 签到任务：替代原 [OKSignService]（IntentService，specialUse 前台服务）。
 *
 * WorkManager 驱动，遍历所有已登录账号逐个签到（复用 [SingleAccountSigner]），
 * 前台通知展示进度，异常自动退避重试。
 */
class OKSignWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params), ProgressListener {

    private val notificationManager = NotificationManagerCompat.from(appContext)

    private var lastSignData: SignDataBean? = null
    private var accountSignedCount = 0
    private var accountTotalCount = 0
    private var totalSignedCount = 0

    override suspend fun doWork(): Result {
        val accounts = try {
            DatabaseUtil.getAllAccounts()
        } catch (_: Exception) {
            return retryOrFail()
        }
        if (accounts.isEmpty()) {
            updateNotification(
                getString(R.string.title_oksign_fail),
                getString(R.string.text_login_first),
                NOTIFICATION_ID_RESULT
            )
            return Result.success()
        }
        try {
            setForeground(createForegroundInfo())
        } catch (_: Exception) {
            // 前台化失败（系统限制等）不阻断签到本身
        }
        accounts.forEach { account ->
            accountSignedCount = 0
            accountTotalCount = 0
            lastSignData = null
            try {
                SingleAccountSigner(applicationContext, account)
                    .setProgressListener(this)
                    .start()
            } catch (_: Exception) {
                updateNotification(
                    getString(R.string.title_oksign_fail),
                    getString(R.string.title_forum_name, account.name),
                    NOTIFICATION_ID_RESULT
                )
            }
            totalSignedCount += accountSignedCount
        }
        updateNotification(
            getString(R.string.title_oksign_finish),
            if (totalSignedCount > 0) getString(R.string.text_oksign_done, totalSignedCount)
            else getString(R.string.text_oksign_no_signable),
            NOTIFICATION_ID_RESULT,
            launchIntent()
        )
        return Result.success()
    }

    private fun retryOrFail(): Result =
        if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()

    private fun getString(resId: Int, vararg formatArgs: Any?): String =
        applicationContext.getString(resId, *formatArgs)

    private fun launchIntent(): Intent? =
        applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)

    private fun createForegroundInfo(): ForegroundInfo {
        val notification = buildNotification(
            getString(R.string.title_loading_data),
            getString(R.string.text_please_wait)
        ).build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        notificationManager.createNotificationChannel(
            NotificationChannelCompat.Builder(
                NOTIFICATION_CHANNEL_ID,
                NotificationManagerCompat.IMPORTANCE_LOW
            )
                .setName(getString(R.string.title_oksign))
                .setLightsEnabled(false)
                .setShowBadge(false)
                .build()
        )
    }

    private fun buildNotification(title: String, text: String?): NotificationCompat.Builder {
        createNotificationChannel()
        return NotificationCompat.Builder(applicationContext, NOTIFICATION_CHANNEL_ID)
            .setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)
            .setContentText(text)
            .setContentTitle(title)
            .setSubText(getString(R.string.title_oksign))
            .setSmallIcon(R.drawable.ic_oksign)
            .setAutoCancel(true)
            .setStyle(NotificationCompat.BigTextStyle())
            .setColor(ThemeUtils.getColorByAttr(applicationContext, R.attr.colorPrimary))
    }

    private fun updateNotification(
        title: String,
        text: String?,
        notificationId: Int = NOTIFICATION_ID,
        intent: Intent? = null
    ) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        notificationManager.notify(
            notificationId,
            buildNotification(title, text)
                .apply {
                    if (intent != null) {
                        setContentIntent(
                            PendingIntent.getActivity(
                                applicationContext,
                                0,
                                intent,
                                pendingIntentFlagImmutable()
                            )
                        )
                    }
                }
                .build()
        )
    }

    override fun onStart(total: Int) {
        accountTotalCount = total
        updateNotification(getString(R.string.title_start_sign), null)
    }

    override fun onProgressStart(signDataBean: SignDataBean, current: Int, total: Int) {
        lastSignData = signDataBean
        updateNotification(
            getString(R.string.title_signing_progress, signDataBean.userName, current, total),
            getString(R.string.title_forum_name, signDataBean.forumName)
        )
    }

    override fun onProgressFinish(
        signDataBean: SignDataBean,
        signResultBean: SignResultBean,
        current: Int,
        total: Int
    ) {
        val userInfo = signResultBean.userInfo
        updateNotification(
            getString(R.string.title_signing_progress, signDataBean.userName, current + 1, total),
            if (userInfo?.signBonusPoint != null)
                getString(
                    R.string.text_singing_progress_exp,
                    signDataBean.forumName,
                    userInfo.signBonusPoint
                )
            else
                getString(R.string.text_singing_progress, signDataBean.forumName)
        )
    }

    override fun onFinish(success: Boolean, signedCount: Int, total: Int) {
        accountSignedCount = signedCount
    }

    override fun onFailure(current: Int, total: Int, errorCode: Int, errorMsg: String) {
        lastSignData?.let {
            updateNotification(
                getString(R.string.title_oksign_fail),
                getString(R.string.text_singing_progress_fail, it.forumName, errorCode, errorMsg)
            )
        } ?: updateNotification(getString(R.string.title_oksign_fail), errorMsg)
    }

    companion object {
        const val WORK_NAME = "oksign"
        const val NOTIFICATION_CHANNEL_ID = "1"
        const val NOTIFICATION_ID = 1
        private const val NOTIFICATION_ID_RESULT = 2
        private const val MAX_RETRIES = 3

        /**
         * 入队签到任务（同一时刻仅保留一个）。
         * 调用前请先更新 signDay 标记（见 [com.huanchengfly.tieba.post.utils.TiebaUtil.startSign]）。
         */
        fun startSign(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<OKSignWorker>()
                    .setBackoffCriteria(
                        BackoffPolicy.EXPONENTIAL,
                        WorkRequest.MIN_BACKOFF_MILLIS,
                        TimeUnit.MILLISECONDS
                    )
                    .build()
            )
        }
    }
}
