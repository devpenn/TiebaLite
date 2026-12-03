package com.huanchengfly.tieba.post.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.huanchengfly.tieba.post.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.swiftzer.semver.SemVer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * 应用内更新：检测 GitHub Release 新版本 → 弹窗 → 下载 → 唤起系统安装。
 *
 * - 检测源：https://github.com/devpenn/TiebaLite 的 Releases（公开仓，无需鉴权）
 * - tag 规范见 README「版本管理」：v1.0.0-beta.1 / v1.0.0，SemVer 比较，大于本地版本即提示
 * - APK 下载到 cache/update/ 后经 FileProvider 唤起安装器
 */
object AppUpdater {
    private const val RELEASES_API =
        "https://api.github.com/repos/devpenn/TiebaLite/releases?per_page=5"

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    // GitHub 直连不稳定（部分网络不可达），失败时依次尝试公共加速反代
    private const val GITHUB_MIRRORS = "https://ghfast.top/,https://gh-proxy.com/"

    /** 依次尝试各地址，返回首个成功响应（使用后关闭） */
    private inline fun <T> fetchFallback(
        crossinline buildUrl: (mirrorPrefix: String) -> String,
        timeoutSeconds: Long,
        block: (okhttp3.Response) -> T?,
    ): T? {
        val urls = sequence {
            yield(buildUrl(""))
            GITHUB_MIRRORS.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                .forEach { yield(buildUrl("$it/")) }
        }
        for (url in urls) {
            runCatching {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "TiebaLite-Updater")
                    .build()
                okHttpClient.newBuilder()
                    .callTimeout(timeoutSeconds, TimeUnit.SECONDS)
                    .build()
                    .newCall(request).execute().use { response ->
                        if (response.isSuccessful) return block(response)
                    }
            }
        }
        return null
    }

    /** 当前安装包的版本名（去掉 CI 构建元数据后缀） */
    fun currentVersion(context: Context): String {
        val raw = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        return raw.substringBefore('+')
    }

    /**
     * 检测新版本：最新 release 的 tag 大于本地版本时返回信息，否则 null。
     */
    suspend fun checkUpdate(context: Context): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val body = fetchFallback(
                buildUrl = { prefix ->
                    if (prefix.isEmpty()) RELEASES_API
                    else prefix + RELEASES_API.removePrefix("https://")
                },
                timeoutSeconds = 15,
            ) { response -> response.body?.string() } ?: return@runCatching null
            val releases = JSONArray(body)
                if (releases.length() == 0) return@runCatching null
                val latest = releases.getJSONObject(0)
                val tag = latest.optString("tag_name").removePrefix("v").substringBefore('+')
                val apkUrl = latest.optJSONArray("assets")?.let { assets ->
                    (0 until assets.length())
                        .asSequence()
                        .map { assets.getJSONObject(it) }
                        .filter { it.optString("name").endsWith(".apk") }
                        .map { it.optString("browser_download_url") }
                        .firstOrNull()
                } ?: return@runCatching null
                val local = SemVer.parse(currentVersion(context))
                val remote = SemVer.parse(tag)
                if (remote > local) {
                    UpdateInfo(
                        version = tag,
                        body = latest.optString("body").ifBlank { null },
                        apkUrl = apkUrl,
                    )
                } else {
                    null
                }
        }.getOrNull()
    }

    /**
     * 下载 APK 并唤起安装（阻塞调用方直到下载完成，请在后台线程调用）。
     * onProgress: 0..100
     */
    fun downloadAndInstall(
        context: Context,
        info: UpdateInfo,
        onProgress: (Int) -> Unit = {},
    ) {
        val dir = File(context.cacheDir, "update").apply { mkdirs() }
        val target = File(dir, "update_${info.version}.apk")
        var lastError: Throwable? = null
        // 直连失败依次尝试加速反代下载
        for (prefix in buildList {
            add("")
            GITHUB_MIRRORS.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                .forEach { add("$it/") }
        }) {
            val url = if (prefix.isEmpty()) info.apkUrl
            else prefix + info.apkUrl.removePrefix("https://")
            runCatching {
                val request = Request.Builder().url(url).build()
                okHttpClient.newBuilder()
                    .callTimeout(5, TimeUnit.MINUTES)
                    .build()
                    .newCall(request).execute().use { response ->
                        require(response.isSuccessful) { "HTTP ${response.code}" }
                        val source = response.body?.byteStream() ?: error("empty body")
                        val total = (response.body?.contentLength() ?: -1L).coerceAtLeast(1L)
                        source.use { input ->
                            target.outputStream().use { output ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                var read: Int
                                var done = 0L
                                var lastPercent = -1
                                while (input.read(buffer).also { read = it } != -1) {
                                    output.write(buffer, 0, read)
                                    done += read
                                    val percent = (done * 100 / total).toInt().coerceIn(0, 100)
                                    if (percent != lastPercent) {
                                        lastPercent = percent
                                        onProgress(percent)
                                    }
                                }
                            }
                        }
                    }
                installApk(context, target)
                return
            }.onFailure { lastError = it }
        }
        throw lastError ?: error("download failed")
    }

    private fun installApk(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.share.FileProvider", apk
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * 检测 + 弹窗 + 下载安装一条龙（供设置页手动检查与启动自动检查复用）。
     * 返回：true=有新版本（或已开始更新流程）；false=已是最新。
     */
    suspend fun checkAndPrompt(activity: Activity): Boolean {
        val info = checkUpdate(activity) ?: return false
        showUpdateDialog(activity, info)
        return true
    }

    private fun showUpdateDialog(activity: Activity, info: UpdateInfo) {
        MaterialAlertDialogBuilder(activity)
            .setTitle(activity.getString(R.string.update_available_title, info.version))
            .setMessage(info.body ?: activity.getString(R.string.update_no_notes))
            .setPositiveButton(R.string.update_action) { _, _ ->
                showDownloadAndInstall(activity, info)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showDownloadAndInstall(activity: Activity, info: UpdateInfo) {
        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(activity.getString(R.string.update_downloading, info.version))
            .setMessage("0%")
            .setCancelable(false)
            .create()
        dialog.show()
        AppScope.launch {
            val ok = runCatching {
                downloadAndInstall(activity, info) { percent ->
                    activity.runOnUiThread {
                        dialog.setMessage("$percent%")
                    }
                }
            }.isSuccess
            if (!ok) {
                activity.runOnUiThread {
                    dialog.dismiss()
                    MaterialAlertDialogBuilder(activity)
                        .setTitle(R.string.update_failed_title)
                        .setPositiveButton(android.R.string.ok, null)
                        .show()
                }
            }
        }
    }

    data class UpdateInfo(
        val version: String,
        val body: String?,
        val apkUrl: String,
    )

    private const val DEFAULT_BUFFER_SIZE = 8 * 1024
}
