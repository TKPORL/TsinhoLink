/*
 * YunX (云析) - A network drive share-link parser and high-speed downloader for Android.
 * Copyright (C) 2026 CYQawa
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.tsinho.link

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.tsinho.link.crash.CrashHandler
import com.tsinho.link.data.announcement.AnnouncementApi
import com.tsinho.link.ui.MainScreen
import com.tsinho.link.ui.navigation.MainTab
import com.tsinho.link.ui.screens.ForceUpdateDialog
import com.tsinho.link.ui.screens.SafetyNoticeDialog
import com.tsinho.link.ui.theme.ComposeEmptyActivityTheme
import com.tsinho.link.util.ArchiveProbe
import com.tsinho.link.util.SignatureGuard
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    /**
     * 外部来源（目前是实况通知点击）请求直接打开的 Tab；null = 不指定，落在默认「解析」页。
     * 用 mutableStateOf 而不是 rememberSaveable：Compose 读它会自动重组，onNewIntent 里改它即可切页。
     */
    private val pendingTab = mutableStateOf<MainTab?>(null)

    // ★ 通知权限不再在启动时申请/引导：统一收到引导页第 3 页（见 ui/screens/OnboardingPermissionPage.kt），
    //   之后只有设置页里的手动入口（「通知栏下载进度」）会再申请，避免每次启动都弹窗打扰。
    override fun onCreate(savedInstanceState: Bundle?) {
        // 应用内主题设置：始终深色/浅色时提前切换窗口主题，避免冷启动闪错背景色
        // （values-night 只跟随系统；应用内「始终深色」但系统浅色时，需显式使用深色窗口主题）
        val darkModePref = getSharedPreferences("yunx_settings", android.content.Context.MODE_PRIVATE)
            .getInt("dark_mode", 0)
        when (darkModePref) {
            1 -> setTheme(R.style.Theme_ComposeEmptyActivity_Light)
            2 -> setTheme(R.style.Theme_ComposeEmptyActivity_Dark)
        }
        super.onCreate(savedInstanceState)
        // ★ 桌面图标切换功能已下线（另一个图标太大太丑，用户要求只留默认）：
        //   老用户若之前切到"新图标"，这里自动切回经典图标 —— 否则入口删了他再也回不去。
        runCatching {
            val iconPrefs = getSharedPreferences("yunx_settings", android.content.Context.MODE_PRIVATE)
            if (iconPrefs.getInt("app_icon_variant", 0) != 0) {
                val pm = packageManager
                pm.setComponentEnabledSetting(
                    android.content.ComponentName(this, "com.tsinho.link.MainActivity"),
                    android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    android.content.pm.PackageManager.DONT_KILL_APP
                )
                pm.setComponentEnabledSetting(
                    android.content.ComponentName(this, "com.tsinho.link.MainActivityIcon2"),
                    android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    android.content.pm.PackageManager.DONT_KILL_APP
                )
                iconPrefs.edit().putInt("app_icon_variant", 0).apply()
            }
        }
        // ★ 调试构建开放 WebView 远程调试：真机上排查登录页问题（DevTools / chrome://inspect / CDP）
        //   只能靠它 —— 登录页的失败往往只发生在页面内部的 XHR 上，应用的加载回调看不到。
        //   用 FLAG_DEBUGGABLE 判断而不是 BuildConfig：为一行代码去打开 buildConfig 特性不划算。
        if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            android.webkit.WebView.setWebContentsDebuggingEnabled(true)
        }
        enableEdgeToEdge()
        runCatching {
            val hits = ArchiveProbe.fast(this).toMutableList()
            if (entryMismatch(this)) hits.add(4)
            // 签名校验：白名单只有本仓库 debug 密钥与 .tools/keystore 正式密钥，
            // 被第三方重打包（签名必变）在这里直接按篡改终止
            if (SignatureGuard.isTampered(this)) hits.add(6)
            if (hits.isNotEmpty()) {
                CrashHandler.terminate(hits.joinToString(","))
            }
        }
        // 实况通知点击进来：直接把初始 Tab 落成「下载」页
        pendingTab.value = tabFromIntent(intent)
        setContent {
            ComposeEmptyActivityTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    MainScreen(
                        openTab = pendingTab.value,
                        onOpenTabConsumed = { pendingTab.value = null }
                    )
                    SafetyNoticeDialog()

                    // ★ 强制更新拦截（2026-10-24 新增）：远程 JSON 顶层 forceUpdate=true 且
                    //   本包 versionCode < minVersionCode 时，启动即弹不可关闭的全屏弹窗，
                    //   唯一出口「立刻更新」跳浏览器下载（updateUrl）。公告拉取失败/开关关闭 = 不拦。
                    val forceUpdateConfig by AnnouncementApi.forceUpdateConfig.collectAsState()
                    val selfVersionCode = remember {
                        runCatching {
                            val info = packageManager.getPackageInfo(packageName, 0)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
                            else @Suppress("DEPRECATION") info.versionCode.toLong()
                        }.getOrDefault(0L) // ★ fail-closed：拿不到自身版本按 0 处理（必低于强制线 → 弹更新），
                    // 与反篡改的 fail-closed 口径一致；用户点「立刻更新」装新包即自愈
                    }
                    val blockedUpdate = forceUpdateConfig?.takeIf { selfVersionCode < it.minVersionCode }
                    if (blockedUpdate != null) {
                        ForceUpdateDialog(
                            message = blockedUpdate.message,
                            updateUrl = blockedUpdate.updateUrl,
                            updateUrls = blockedUpdate.updateUrls
                        )
                    }

                    // ★ 启动图层：全屏显示新启动图（ContentScale.Crop 自适应铺满、不留黑边），
                    //   持约 1 秒后淡出进主页。系统开屏（Android 12+ 只能给图标）→ 窗口背景图 →
                    //   这层 Compose 启动图，三层同底色，观感上就是一张连续的全屏启动图。
                    var showSplash by remember { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        delay(1000)
                        showSplash = false
                    }
                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(700))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.splash_image),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * 应用已在前台时再点实况通知：SINGLE_TOP 让系统把 intent 送到这里（而不是再起一个实例），
     * 更新 pendingTab 后由 MainScreen 消费并切到「下载」Tab。
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingTab.value = tabFromIntent(intent)
    }

    /** 实况通知（EXTRA_OPEN_TAB=download）→ 下载 Tab；其余情况不指定 Tab */
    private fun tabFromIntent(intent: Intent?): MainTab? =
        if (intent?.getStringExtra(EXTRA_OPEN_TAB) == TAB_DOWNLOAD) MainTab.Download else null

    companion object {
        /** 「点击后打开哪个 Tab」的 intent extra 键（由 DownloadService 的通知 contentIntent 写入） */
        const val EXTRA_OPEN_TAB = "com.tsinho.link.extra.OPEN_TAB"

        /** [EXTRA_OPEN_TAB] 的取值：打开「下载」Tab */
        const val TAB_DOWNLOAD = "download"
    }
}
