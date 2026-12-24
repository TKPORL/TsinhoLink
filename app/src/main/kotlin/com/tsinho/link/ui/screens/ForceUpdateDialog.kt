/*
 * TsinhoLink - 网盘 / 视频分享链接解析与高速下载工具
 *
 * 强制更新拦截弹窗：版本低于远程 minVersionCode 时启动必弹，
 * 无关闭按钮、点外部/返回键均无效，唯一出口是「立刻更新」（跳浏览器下载最新包）。
 */

package com.tsinho.link.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tsinho.link.data.network.HttpClients
import com.tsinho.link.ui.theme.TshinCard
import com.tsinho.link.ui.theme.TshinPrimaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 强制更新弹窗（远程开关：announcement.json 顶层 forceUpdate + minVersionCode + updateUrl）。
 *
 * ★ 三个"关不掉"：`onDismissRequest` 留空（返回键无效）、`dismissOnClickOutside = false`
 *   （点外部无效）、没有第二个按钮（唯一出口就是更新）。
 * 更新走浏览器下载（不申请安装权限，下载完用户自己点安装，最稳）。
 *
 * ★ 多下载源（2026-12-02）：`updateUrls` 里按优先级放 Gitee 与 GitHub Release 两条，
 *   点「立刻更新」时**现场探测**，谁通就跳谁。原因：Gitee raw 的大文件在部分网络下不可达，
 *   用户只能开代理；两条源互补能把"点了更新没反应"降到最低。全部失败则退回第一条。
 *
 * ★ 百度网盘链接（2026-12-24 起主更新渠道）：`updateUrl` 改成 pan.baidu.com 分享链接后，
 *   打开是**网页**（text/html），绝不能走 Range 探测 —— 会被判"不可用"。含 pan.baidu.com /
 *   yun.baidu.com 的地址直接跳过探测、直接开浏览器；其余直链行为不变。
 */
@Composable
fun ForceUpdateDialog(
    message: String?,
    updateUrl: String,
    updateUrls: List<String> = emptyList()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }

    // 主链接排最前，其余保持调用方顺序；空值剔除
    val candidates = remember(updateUrl, updateUrls) {
        (listOf(updateUrl) + updateUrls).map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }

    Dialog(
        onDismissRequest = { /* 刻意空实现：强制更新不允许关闭 */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        TshinCard {
            Text(
                text = "发现新版本",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message ?: "当前版本过旧，已停止服务。请更新到最新版本后继续使用。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(18.dp))
            TshinPrimaryButton(
                text = "立刻更新",
                loading = checking,
                loadingText = "选择可用线路…",
                enabled = !checking,
                onClick = {
                    if (!checking) {
                        // 百度网盘分享链接 = 网页，不能当直链探测：直接打开浏览器让用户登录网盘下载
                        val first = candidates.firstOrNull()
                        if (first != null && isNetdiskShareUrl(first)) {
                            openUrl(context, first)
                        } else {
                            scope.launch {
                                checking = true
                                // 探测是网络操作，必须离开主线程；单条 3 秒，两条 → 最坏 6 秒
                                val picked = withContext(Dispatchers.IO) { pickReachable(candidates) }
                                    ?: candidates.firstOrNull()
                                checking = false
                                picked?.let { url -> openUrl(context, url) }
                            }
                        }
                    }
                }
            )
        }
    }
}

/** 是否为网盘分享页（打开是网页，不是可 Range 探测的直链） */
private fun isNetdiskShareUrl(url: String): Boolean {
    val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("").lowercase()
    return host.endsWith("pan.baidu.com") || host.endsWith("yun.baidu.com")
}

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/**
 * 依次探测下载源，返回第一条可用的；全部不可用返回 null。
 *
 * 用 `Range: bytes=0-0` 只取 1 字节：能完整走一遍 302（跳到对象存储），又不会真拉 6MB。
 * 判定：2xx/3xx 且不是 HTML 错误页。
 */
private fun pickReachable(urls: List<String>): String? {
    if (urls.isEmpty()) return null
    val probeClient = HttpClients.apiClient().newBuilder()
        .callTimeout(3, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
    urls.forEach { url ->
        // 网盘分享页是网页：Range 探测必然拿到 text/html 被误判失败，直接视为可用（点击时已交给浏览器）
        if (isNetdiskShareUrl(url)) return url
        val ok = runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-0")
                .get()
                .build()
            probeClient.newCall(req).execute().use { resp ->
                val html = resp.header("Content-Type").orEmpty().contains("text/html", true)
                resp.code in 200..399 && !html
            }
        }.getOrDefault(false)
        if (ok) return url
    }
    return null
}
