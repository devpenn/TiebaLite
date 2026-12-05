package com.huanchengfly.tieba.post.utils

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogPositiveButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.swiftzer.semver.SemVer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * 应用内更新：检测 GitHub Release 新版本 → 应用内弹窗（与全局风格一致）→ 下载 → 唤起系统安装。
 *
 * - 检测源：https://github.com/devpenn/TiebaLite 的 Releases（公开仓，无需鉴权）
 * - tag 规范见 README「版本管理」：v1.0.0-beta.1 / v1.0.0，SemVer 比较，大于本地版本即提示
 * - GitHub 直连不稳定时自动降级到公共加速反代
 * - UI 状态（pendingUpdate/downloadVersion/downloadPercent）由 [AppUpdaterHost] 以
 *   全局 Compose Dialog 展示，保证与 app 主题风格一致
 */
object AppUpdater {
    private const val REPO_PATH = "devpenn/TiebaLite"

    /** 本项目 GitHub 仓库地址（更新检测源 + 关于页「开源代码」入口的唯一来源） */
    const val REPO_URL = "https://github.com/$REPO_PATH"

    private const val RELEASES_API =
        "https://api.github.com/repos/$REPO_PATH/releases?per_page=5"

    // GitHub 直连不稳定（部分网络不可达），失败时依次尝试公共加速反代
    private const val GITHUB_MIRRORS = "https://gh-proxy.com/,https://ghfast.top/"

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    // ---- 全局 UI 状态（AppUpdaterHost 观察）----
    var pendingUpdate by mutableStateOf<UpdateInfo?>(null)
        internal set
    var downloadVersion by mutableStateOf<String?>(null)
        internal set
    var downloadPercent by mutableStateOf(0)
        internal set

    enum class CheckResult { HAS_UPDATE, UP_TO_DATE, FAILED }

    /** 依次尝试各地址（直连 + 反代），返回首个成功响应体（已关闭） */
    private inline fun fetchBody(
        crossinline buildUrl: (mirrorPrefix: String) -> String,
        timeoutSeconds: Long,
    ): String? {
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
                        if (response.isSuccessful) return response.body?.string()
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
     * 检测新版本。返回 null 表示本地已是最新；
     * 网络失败抛异常（调用方决定如何提示）。
     */
    suspend fun checkUpdate(context: Context): UpdateInfo? = withContext(Dispatchers.IO) {
        val body = fetchBody(
            buildUrl = { prefix ->
                if (prefix.isEmpty()) RELEASES_API
                else prefix + RELEASES_API.removePrefix("https://")
            },
            timeoutSeconds = 15,
        ) ?: throw IllegalStateException("all sources failed")
        val releases = JSONArray(body)
        // 取第一个带 APK 资产的 release：最新条目若漏传了 APK（如先发版后补传）不应误判「已是最新」
        val latest = (0 until releases.length()).asSequence()
            .map { releases.getJSONObject(it) }
            .firstOrNull { rel ->
                rel.optJSONArray("assets")?.run {
                    (0 until length()).any { getJSONObject(it).optString("name").endsWith(".apk") }
                } == true
            } ?: return@withContext null
        val tag = latest.optString("tag_name").removePrefix("v").substringBefore('+')
        val apkUrl = latest.optJSONArray("assets")?.let { assets ->
            (0 until assets.length())
                .asSequence()
                .map { assets.getJSONObject(it) }
                .filter { it.optString("name").endsWith(".apk") }
                .map { it.optString("browser_download_url") }
                .firstOrNull()
        } ?: return@withContext null
        val local = SemVer.parse(currentVersion(context))
        val remote = SemVer.parse(tag)
        if (remote > local) {
            UpdateInfo(
                version = tag,
                body = cleanReleaseNotes(latest.optStringBody()),
                apkUrl = apkUrl,
            )
        } else {
            null
        }
    }

    /** 检测并置全局弹窗状态（手动检查与启动自动检测共用） */
    suspend fun checkAndShow(context: Context): CheckResult =
        try {
            val info = checkUpdate(context)
            if (info != null) {
                pendingUpdate = info
                CheckResult.HAS_UPDATE
            } else {
                CheckResult.UP_TO_DATE
            }
        } catch (e: Exception) {
            CheckResult.FAILED
        }

    /** 开始下载（更新全局进度状态），完成后唤起安装器；失败抛异常 */
    suspend fun download(context: Context, info: UpdateInfo): Unit =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "update").apply { mkdirs() }
            val target = File(dir, "update_${info.version}.apk")
            var lastError: Throwable? = null
            for (prefix in buildList {
                add("")
                GITHUB_MIRRORS.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    .forEach { add("$it/") }
            }) {
                val url = if (prefix.isEmpty()) info.apkUrl
                else prefix + info.apkUrl.removePrefix("https://")
                runCatching {
                    downloadTo(url, target) { percent -> downloadPercent = percent }
                    installApk(context, target)
                    return@withContext
                }.onFailure { lastError = it }
            }
            throw lastError ?: error("download failed")
        }

    private fun downloadTo(
        url: String,
        target: File,
        onProgress: (Int) -> Unit,
    ) {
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
                        val buffer = ByteArray(8 * 1024)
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

    data class UpdateInfo(
        val version: String,
        val body: String?,
        val apkUrl: String,
    )

    /** release 说明的 markdown 转纯文本：去标题/加粗/列表符号，压空行，截前 24 行 */
    private fun cleanReleaseNotes(body: String?): String? {
        if (body.isNullOrBlank()) return null
        val lines = body.split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { it.replace(Regex("^#{1,6}\\s*"), "").replace(Regex("^[\\-*+]\\s+"), "· ") }
            .map { it.replace("**", "") }
        return lines.take(24).joinToString("\n")
    }
}

private fun JSONObject.optStringBody(): String =
    takeIf { has("body") && !isNull("body") }
        ?.optString("body")
        ?.takeUnless { it.isBlank() || it.equals("null", ignoreCase = true) }
        .orEmpty()
