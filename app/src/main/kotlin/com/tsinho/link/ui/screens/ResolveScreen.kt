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

package com.tsinho.link.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.mutableFloatStateOf
import kotlinx.coroutines.delay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tsinho.link.R
import com.tsinho.link.data.db.BookmarkEntity
import com.tsinho.link.data.network.GitHubLinkParser
import com.tsinho.link.data.network.ShareLinkParser
import com.tsinho.link.data.publicparse.PublicParseChannel
import com.tsinho.link.ui.components.TutorialGuideDialog
import com.tsinho.link.ui.viewmodel.PublicParseViewModel

import com.tsinho.link.data.network.SharePlatform
import com.tsinho.link.data.network.video.VideoLinkParser
import com.tsinho.link.ui.SnackbarController
import com.mikepenz.markdown.m3.Markdown
import com.tsinho.link.ui.components.FileNameText
import com.tsinho.link.ui.components.GitHubMarkdownImageTransformer
import com.tsinho.link.ui.components.compactMarkdownTypography
import com.tsinho.link.ui.items.logoRes
import com.tsinho.link.ui.resolve.DownloadLinkDialog
import com.tsinho.link.ui.resolve.ShareDetailScreen
import com.tsinho.link.ui.viewmodel.BaiduCloudViewModel
import com.tsinho.link.ui.viewmodel.BookmarkViewModel
import com.tsinho.link.ui.viewmodel.C139CloudViewModel
import com.tsinho.link.ui.viewmodel.GuangYaCloudViewModel
import com.tsinho.link.ui.viewmodel.Pan115CloudViewModel
import com.tsinho.link.ui.viewmodel.Pan123CloudViewModel
import com.tsinho.link.ui.viewmodel.QuarkCloudViewModel
import com.tsinho.link.ui.viewmodel.ResolveUiState
import com.tsinho.link.ui.viewmodel.ResolveViewModel
import com.tsinho.link.ui.viewmodel.UCCoudViewModel
import com.tsinho.link.ui.viewmodel.XunleiCloudViewModel
import com.tsinho.link.ui.components.YunXLoading
import com.tsinho.link.ui.theme.ThemeController
import com.tsinho.link.ui.theme.effectsDefault
import com.tsinho.link.ui.theme.effectsFast
import com.tsinho.link.ui.theme.spatialDefault
import com.tsinho.link.ui.theme.spatialFast
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.ui.graphics.SolidColor
import com.tsinho.link.data.db.DownloadTaskEntity
import com.tsinho.link.data.download.DownloadPlatform
import com.tsinho.link.ui.theme.TshinCard
import com.tsinho.link.ui.theme.TshinChevron
import com.tsinho.link.ui.theme.TshinEmptyHint
import com.tsinho.link.ui.theme.TshinIconTile
import com.tsinho.link.ui.theme.TshinPill
import com.tsinho.link.ui.theme.TshinPrimaryButton
import com.tsinho.link.ui.theme.TshinRadius
import com.tsinho.link.ui.theme.TshinRowDivider
import com.tsinho.link.ui.theme.TshinSectionHeader
import com.tsinho.link.ui.theme.TshinSpace

/**
 * 解析页：输入分享链接与提取码 → 解析 → 展示分享详情 → 获取下载直链。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResolveScreen(
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: ResolveViewModel,
    /** 夸克云盘浏览 ViewModel（分享文件转存目录选择用） */
    quarkCloudViewModel: QuarkCloudViewModel,
    /** 迅雷网盘云盘浏览 ViewModel（迅雷分享转存目录选择用） */
    xunleiCloudViewModel: XunleiCloudViewModel,
    /** 百度网盘云盘浏览 ViewModel（百度分享转存目录选择用） */
    baiduCloudViewModel: BaiduCloudViewModel,
    /** 139 网盘云盘浏览 ViewModel（139 分享转存目录选择用） */
    c139CloudViewModel: C139CloudViewModel,
    /** UC 网盘云盘浏览 ViewModel（UC 分享转存目录选择用） */
    ucCloudViewModel: UCCoudViewModel,
    /** 123 云盘浏览 ViewModel（123 分享转存目录选择用） */
    pan123CloudViewModel: Pan123CloudViewModel,
    /** 115 网盘浏览 ViewModel（115 分享转存目录选择用） */
    pan115CloudViewModel: Pan115CloudViewModel,
    /** 光鸭云盘浏览 ViewModel（光鸭分享转存目录选择用） */
    guangyaCloudViewModel: GuangYaCloudViewModel,
    /** 收藏 ViewModel：主页快捷方式（已添加到主页的收藏链接）数据源 */
    bookmarkViewModel: BookmarkViewModel,
    /** 打开「收藏网盘链接」页（主页快捷方式区块的「管理」入口） */
    onOpenBookmarks: () -> Unit,
    /** 是否进入了「分享内容」详情页（让宿主隐藏全局顶栏 —— 详情页自带返回栏） */
    onDetailChanged: (Boolean) -> Unit = {},
    /** 最近下载任务（与下载页同一份数据），首页「最近解析」取前 5 条 */
    recentDownloads: List<DownloadTaskEntity> = emptyList(),
    /** 切到下载页（「最近解析」条目与「查看全部」都走它） */
    onOpenDownloads: () -> Unit = {},
    /** 深链接 / 外部分享进来的待解析文本（分享链接、中文口令、带链接的文案都行）；null = 没有 */
    incomingLink: String? = null,
    /** [incomingLink] 被接手后回调（宿主清空，避免重组时重复解析） */
    onIncomingLinkConsumed: () -> Unit = {},
    /** 首页公告行：最新一条公告标题；null = 不显示该行（公告关闭 / 拉取失败） */
    announcementTitle: String? = null,
    /** 未读公告数（>0 时公告行尾显示未读徽标） */
    announcementUnread: Int = 0,
    /** 打开公告页（首页公告行 / 顶栏铃铛都走它） */
    onOpenAnnouncements: () -> Unit = {},
    /**
     * 公益解析通道（首页内联）：输入框里是百度链接时，下方露出通道按钮与教程入口，
     * 解析结果也直接长在首页（不跳独立页面）。null = 不启用该功能。
     */
    publicParseViewModel: PublicParseViewModel? = null,
    /** 首页统计条：今日下载数 / 进行中 / 已完成（真实数据来自下载任务表） */
    todayDownloads: Int = 0,
    activeDownloads: Int = 0,
    completedDownloads: Int = 0,
    modifier: Modifier = Modifier
) {
    val state = viewModel.uiState
    val downloadLink = viewModel.downloadLink
    val downloadError = viewModel.downloadError
    val context = LocalContext.current
    // 主页快捷方式：已「添加到主页」的收藏，在输入页下方以网格展示
    val homeBookmarks by bookmarkViewModel.homeBookmarks.collectAsState()

    // 详情页文件列表滚动状态（提升到 AnimatedContent 外层：进入文件夹/返回时列表重建，
    // 若放在 ShareDetailScreen 内会随目录切换丢失，导致返回后列表回到顶部）
    val detailListState = rememberLazyListState()
    // 各目录滚动位置记忆（key = 目录路径；进入文件夹/返回时恢复对应位置）
    val detailScrollPositions = remember { mutableStateMapOf<String, Int>() }

    // 输入框状态提升到页面层：进入详情/文件夹再返回时不清空
    // 教程引导弹窗：外层持有（剪贴板弹窗 / 深链接 / 内层卡片与按钮都触发它）
    var showTutorialGuide by remember { mutableStateOf(false) }
    var link by rememberSaveable { mutableStateOf("") }
    var pwd by rememberSaveable { mutableStateOf("") }
    var pwdEdited by rememberSaveable { mutableStateOf(false) }

    // 深链接 / 外部分享进来：走统一解析入口（先试视频、再试 GitHub / 网盘），
    // 但**直接发起解析**——用户是明确点了链接/分享了链接，不该再让他手动点一次「解析」。
    LaunchedEffect(incomingLink) {
        val text = incomingLink?.trim().orEmpty()
        if (text.isEmpty()) return@LaunchedEffect
        val shareParsed = ShareLinkParser.parse(text)
        link = text
        pwd = shareParsed?.pwd.orEmpty()
        pwdEdited = true
        // ★ 百度链接（含系统分享/深链接带进来的）：不解析，直接弹教程
        if (shareParsed?.platform == SharePlatform.BAIDU) {
            showTutorialGuide = true
        } else {
            viewModel.startVideoResolve(text, shareParsed?.pwd)
        }
        onIncomingLinkConsumed()
    }

    // 剪贴板分享链接提示状态：待提示的剪贴板文本 + 已忽略的文本
    // 用 rememberSaveable：切换 Tab 后返回仍保留（避免「忽略后切页回来又弹」）
    var clipboardSuggestion by rememberSaveable { mutableStateOf<String?>(null) }
    var ignoredClipboard by rememberSaveable { mutableStateOf<String?>(null) }

    // 检测函数：读取剪贴板，满足条件则设置提示（三重触发：组合时 / ON_RESUME / 剪贴板变化）
    val maybeSuggestClipboard: () -> Unit = {
        val text = readClipboardSafely(context)
        if (text != null &&
            // ★ 原来限定 Idle：用户在解析结果页按下 Home 再回来时永远不弹（用户报的"只弹一次"）。
            //   改为「不在加载中」即可 —— 结果页也允许提示，点解析会直接换到新链接的结果。
            state !is ResolveUiState.Loading &&
            text.isNotBlank() &&
            // ★ 用 trim 比较：粘贴到输入框后 link 可能带/不带首尾空白，直接 != 会误判成"新链接"，
            //   于是刚粘贴完就弹出「检测到剪贴板链接」（用户报的粘贴即弹窗）
            text.trim() != link.trim() &&
            text != ignoredClipboard &&
            (ShareLinkParser.parse(text) != null || GitHubLinkParser.parse(text) != null ||
                VideoLinkParser.looksLikeVideoLink(text))
        ) {
            clipboardSuggestion = text
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    // 设置页「自动识别剪贴板」：关闭后不注册监听、不读剪贴板，并立刻收起已有提示
    val clipboardSuggestEnabled = ThemeController.clipboardSuggestEnabled
    DisposableEffect(lifecycleOwner, clipboard, clipboardSuggestEnabled) {
        if (!clipboardSuggestEnabled) {
            clipboardSuggestion = null
            onDispose { }
        } else {
            // 剪贴板变化立即检测（前台最灵敏，复制即提示）
            val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
                maybeSuggestClipboard()
                // 部分 ROM 剪贴板内容写入有延迟，300ms 后重试一次
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    maybeSuggestClipboard()
                }, 300)
            }
            clipboard.addPrimaryClipChangedListener(clipListener)
            // 打开应用 / 从后台切回时检测
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    maybeSuggestClipboard()
                    // 刚回前台时系统可能还没放开剪贴板读取（Android 12+），补查两次
                    val handler = android.os.Handler(android.os.Looper.getMainLooper())
                    handler.postDelayed({ maybeSuggestClipboard() }, 400)
                    handler.postDelayed({ maybeSuggestClipboard() }, 1000)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            // 冷启动兜底：**不要立即检测** ——
            // ① 系统启动图（SplashScreen）还没消失时读剪贴板常拿到 null（Android 12+ 未获得焦点不放开）；
            // ② 即使读到了，弹窗也会盖在启动图上（用户截图就是这样）。
            // 改为延时链：splash 消失后再查 3 次，兼顾"读得太早"和"写入延迟"。
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val retries = longArrayOf(700L, 1500L, 2600L)
            retries.forEach { delay ->
                handler.postDelayed({ maybeSuggestClipboard() }, delay)
            }
            onDispose {
                clipboard.removePrimaryClipChangedListener(clipListener)
                lifecycleOwner.lifecycle.removeObserver(observer)
                handler.removeCallbacksAndMessages(null)
            }
        }
    }

    // Android 11 及以下：轻量轮询兜底（2s 一次）。
    // 部分 ROM（如 vivo）剪贴板监听不触发时仍能识别；Android 12+ 读剪贴板会弹系统提示，不轮询。
    // 设置页关闭开关后同样不轮询（此时应用完全不读剪贴板）。
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        LaunchedEffect(clipboardSuggestEnabled) {
            if (!clipboardSuggestEnabled) return@LaunchedEffect
            while (true) {
                kotlinx.coroutines.delay(2000)
                maybeSuggestClipboard()
            }
        }
    }

    // 链接变化时自动匹配提取码（用户未手动输入时）
    LaunchedEffect(link) {
        if (!pwdEdited && pwd.isEmpty()) {
            ShareLinkParser.parse(link)?.pwd?.let { pwd = it }
        }
    }

    // 下载错误提示
    LaunchedEffect(downloadError) {
        downloadError?.let {
            SnackbarController.show(it)
            viewModel.consumeDownloadError()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // ★ 公益通道已有结果：直接进「分享内容」详情页（与官方链路同一套视觉与交互）
        //   用 if/else 包裹整个状态区，而不是提前 return —— 提前返回会打乱上方那些
        //   remember/LaunchedEffect 的调用顺序（Compose 不允许）。
        val hasPublicResult = publicParseViewModel?.fileList != null
        // 详情页（官方解析结果 / 公益通道结果）自带返回栏与标题，此时宿主顶栏应隐藏
        // ★ 视频结果页（抖音/快手/小红书…）也自带返回栏，必须一起隐藏全局顶栏，
        //   否则顶栏那两个图标会压着结果页标题（用户反复报的问题就出在这：只判了 Detail）
        val inDetail = hasPublicResult ||
            state is ResolveUiState.Detail ||
            state is ResolveUiState.Video ||
            state is ResolveUiState.Loading
        LaunchedEffect(inDetail) { onDetailChanged(inDetail) }
        AnimatedContent(
            targetState = hasPublicResult,
            transitionSpec = { fadeIn(effectsDefault()) togetherWith fadeOut(effectsFast()) },
            label = "publicChannelDetail"
        ) { showDetail ->
            if (showDetail && publicParseViewModel != null) {
                PublicParseDetailScreen(
                    viewModel = publicParseViewModel,
                    onBack = { publicParseViewModel.clearResult() },
                    onOpenDownloads = onOpenDownloads,
                    scrollBehavior = scrollBehavior
                )
            } else {
        // 状态切换过渡：输入态/加载/详情/错误之间平滑淡入淡出（对齐网盘页：不上下移动）
        AnimatedContent(
            targetState = state,
            transitionSpec = {
                fadeIn(effectsDefault()) togetherWith fadeOut(effectsFast())
            },
            label = "resolveState"
        ) { s ->
            when (s) {
                is ResolveUiState.Detail -> ShareDetailScreen(
            session = s.session,
            files = s.files,
            viewModel = viewModel,
            quarkCloudViewModel = quarkCloudViewModel,
            xunleiCloudViewModel = xunleiCloudViewModel,
            baiduCloudViewModel = baiduCloudViewModel,
            c139CloudViewModel = c139CloudViewModel,
            ucCloudViewModel = ucCloudViewModel,
            pan123CloudViewModel = pan123CloudViewModel,
            pan115CloudViewModel = pan115CloudViewModel,
            guangyaCloudViewModel = guangyaCloudViewModel,
            scrollBehavior = scrollBehavior,
            listState = detailListState,
            scrollPositions = detailScrollPositions,
                    // 顶部左上角返回：退出文件页回到输入页（输入框内容保留）
                    onExit = { viewModel.backToInput() },
                    // 列表「返回上一级」：子目录回上级，根目录回输入页
                    onBack = { viewModel.navigateBack() },
                    // GitHub 专属：forked from 头部、README 底部（只在仓库首页显示，进子目录/退回账号列表不残留）
                    extraHeaderContent = if (viewModel.githubAtRepoRoot) {
                        {
                            val parent = viewModel.githubParentFullName
                            if (parent != null) {
                                TextButton(
                                    onClick = { viewModel.openGitHubParentRepo() },
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "forked from $parent",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    } else null,
                    extraFooterContent = if (viewModel.githubAtRepoRoot) {
                        {
                            val md = viewModel.githubReadme
                            val owner = viewModel.githubRepoOwner
                            val repo = viewModel.githubRepoName
                            val branch = viewModel.githubDefaultBranch
                            if (!md.isNullOrBlank() && owner != null && repo != null && branch != null) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "README",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    // 用成熟 GFM 库渲染 README（表格/任务列表/代码高亮/HTML 子集/emoji/自动链接）
                                    // 预处理：相对链接与相对图片补全为绝对 URL（raw.githubusercontent.com）
                                    val processed = remember(md, owner, repo, branch) {
                                        preprocessReadme(md, owner, repo, branch)
                                    }
                                    // 注入自定义图片加载器（OkHttp 自研，无 Coil）
                                    GitHubMarkdownImageTransformer.mirrorPrefix = remember {
                                        com.tsinho.link.data.prefs.SettingsRepository(context)
                                            .githubMirrorPrefix?.ifBlank { null }
                                    }
                                    // 紧凑字号：与更新说明共用同一份排版（见 ui/components/MarkdownTypography.kt）
                                    val compactTypography = remember { compactMarkdownTypography() }
                                    Markdown(
                                        content = processed,
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        typography = compactTypography,
                                        imageTransformer = GitHubMarkdownImageTransformer
                                    )
                                }
                            }
                        }
                    } else null,
                    fileBadge = if (viewModel.isGitHubPlatform) {
                        { file ->
                            val label = viewModel.githubBadges[file.fid]
                            if (!label.isNullOrBlank()) {
                                GitHubBadge(label)
                            }
                        }
                    } else null,
                    // 仅 GitHub 平台启用下拉刷新当前节点
                    onRefresh = if (viewModel.isGitHubPlatform) {
                        { viewModel.refreshGitHubCurrentNode() }
                    } else null,
                    refreshing = viewModel.githubRefreshing
                )
                is ResolveUiState.Loading -> LoadingContent()
                // 视频解析结果：顶部返回与 Detail 一致（回到输入页，输入框内容保留）
                is ResolveUiState.Video -> VideoResultSection(
                    result = s.result,
                    onDownloadMedia = { viewModel.downloadVideoMedia(it) },
                    onDownloadAll = { viewModel.downloadAllVideoMedia() },
                    onDownloadSelected = { viewModel.downloadVideoMedias(it) },
                    onBack = { viewModel.backToInput() }
                )
                else -> ResolveInputContent(
                    onShowTutorialGuide = { showTutorialGuide = true },
                    viewModel = viewModel,
                    scrollBehavior = scrollBehavior,
                    state = s,
                    link = link,
                    onLinkChange = { link = it },
                    pwd = pwd,
                    onPwdChange = {
                        pwd = it
                        pwdEdited = true
                    },
                    onClearLink = {
                        link = ""
                        pwd = ""
                        pwdEdited = false
                    },
                    onClearPwd = { pwd = "" },
                    publicParseViewModel = publicParseViewModel,
                    // 主页快捷方式：点击直接解析（链接回填输入框，返回输入页时能看到当前解析的链接）
                    homeBookmarks = homeBookmarks,
                    onOpenShortcut = { bookmark ->
                        link = bookmark.link
                        pwd = bookmark.pwd
                        pwdEdited = true
                        // GitHub 收藏（收藏时存的仓库链接）不走网盘解析
                        val github = GitHubLinkParser.parse(bookmark.link)
                        if (github != null) {
                            viewModel.startGitHubResolve(github)
                        } else {
                            // 统一入口：先试视频、再试网盘（GitHub 已在上方处理）
                            viewModel.startVideoResolve(bookmark.link, bookmark.pwd)
                        }
                    },
                    onOpenBookmarks = onOpenBookmarks,
                    recentDownloads = recentDownloads,
                    onOpenDownloads = onOpenDownloads,
                    announcementTitle = announcementTitle,
                    announcementUnread = announcementUnread,
                    onOpenAnnouncements = onOpenAnnouncements,
                    todayDownloads = todayDownloads,
                    activeDownloads = activeDownloads,
                    completedDownloads = completedDownloads,
                    onRemoveShortcut = { bookmark ->
                        bookmarkViewModel.setHomePinned(bookmark.id, false)
                    }
                )
            }
        }

        // 剪贴板分享链接提示卡片（仅输入页、有待提示内容时显示，带弹出动画）
        // animatedSuggestion 保留最后提示内容，保证退出动画期间卡片不消失
        var animatedSuggestion by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(clipboardSuggestion) {
            clipboardSuggestion?.let { animatedSuggestion = it }
        }
        AnimatedVisibility(
            // ★ 已改为居中弹窗（见下方 ClipboardSuggestDialog）：顶部小卡片太不显眼、易被顶栏压住
            visible = false && state is ResolveUiState.Idle && clipboardSuggestion != null,
            enter = fadeIn(effectsDefault()) +
                slideInVertically(spatialDefault()) { -it / 2 } +
                scaleIn(tween(250, delayMillis = 60)),   // 保留 tween：弹簧规格无法表达 60ms 延迟
            exit = fadeOut(effectsFast()) +
                slideOutVertically(spatialFast()) { -it / 2 } +
                scaleOut(spatialFast()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            animatedSuggestion?.let { suggestion ->
                val shareParsed = ShareLinkParser.parse(suggestion)
                val githubParsed = GitHubLinkParser.parse(suggestion)
                val videoParsed = VideoLinkParser.parse(suggestion)
                val platformName = when {
                    videoParsed != null -> videoParsed.platform.displayName
                    githubParsed != null -> "GitHub"
                    shareParsed != null -> shareParsed.platform.displayName
                    else -> "网盘"
                }
                val platformLogo = when {
                    videoParsed != null -> videoParsed.platform.logoRes()
                    githubParsed != null -> SharePlatform.GITHUB.logoRes()
                    shareParsed != null -> shareParsed.platform.logoRes()
                    else -> null
                }
                ClipboardSuggestCard(
                    platformName = platformName,
                    platformLogo = platformLogo,
                    onPaste = {
                        link = suggestion
                        pwd = shareParsed?.pwd.orEmpty()
                        pwdEdited = true
                        clipboardSuggestion = null
                        // ★ 百度已停止应用内解析：粘贴进来后要弹教程，不能让用户绕到这里继续走官方链路
                        if (shareParsed?.platform == SharePlatform.BAIDU) {
                            showTutorialGuide = true
                        } else {
                            // 统一入口：先试视频、再试 GitHub、最后网盘
                            viewModel.startVideoResolve(suggestion, shareParsed?.pwd)
                        }
                    },
                    onDismiss = {
                        ignoredClipboard = suggestion
                        clipboardSuggestion = null
                    }
                )
            }
        }
            }
        }
    }

    // 教程引导弹窗（剪贴板/深链接/首页卡片/开始解析 都走它）
    if (showTutorialGuide) {
        TutorialGuideDialog(onDismiss = { showTutorialGuide = false })
    }

    // 剪贴板有链接时的询问弹窗（用户要求：进 App 就该问一句，而不是顶部闪一个小卡片）
    clipboardSuggestion?.let { suggestion ->
        val shareParsed = ShareLinkParser.parse(suggestion)
        val githubParsed = GitHubLinkParser.parse(suggestion)
        val videoParsed = VideoLinkParser.parse(suggestion)
        val platformName = when {
            videoParsed != null -> videoParsed.platform.displayName
            githubParsed != null -> "GitHub"
            shareParsed != null -> shareParsed.platform.displayName
            else -> "网盘"
        }
        AlertDialog(
            onDismissRequest = {
                ignoredClipboard = suggestion
                clipboardSuggestion = null
            },
            icon = { Icon(Icons.Outlined.Link, contentDescription = null) },
            title = { Text("检测到剪贴板链接") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "剪贴板里有一个 $platformName 链接，是否现在解析？",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        suggestion.take(90),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    link = suggestion
                    pwd = shareParsed?.pwd.orEmpty()
                    pwdEdited = true
                    clipboardSuggestion = null
                    // ★ 百度链接：不解析，改为弹教程（否则会进「分享内容」页，点下载又要求登录）
                    if (shareParsed?.platform == SharePlatform.BAIDU) {
                        showTutorialGuide = true
                    } else {
                        viewModel.startVideoResolve(suggestion, shareParsed?.pwd)
                    }
                }) { Text("解析") }
            },
            dismissButton = {
                TextButton(onClick = {
                    ignoredClipboard = suggestion
                    clipboardSuggestion = null
                }) { Text("忽略") }
            }
        )
    }

    // 公益通道缺密码时的输入弹框：此时还没有结果、进不了「分享内容」页，所以在这里弹
    if (publicParseViewModel != null &&
        publicParseViewModel.needPassword &&
        publicParseViewModel.fileList == null
    ) {
        PublicParsePasswordDialog(viewModel = publicParseViewModel)
    }

    // 获取下载直链加载弹窗（转存/取链需要时间，避免无反馈）
    if (viewModel.isFetchingDownloadLink) {
        AlertDialog(
            onDismissRequest = { },
            confirmButton = { },
            title = { Text("获取下载链接") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    YunXLoading(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "正在获取下载链接，请稍候…",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        )
    }

    // 下载直链弹窗
    downloadLink?.let { link ->
        DownloadLinkDialog(
            link = link,
            onDownload = { viewModel.startDownload(link) },
            onDismiss = { viewModel.dismissDownloadDialog() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResolveInputContent(
    viewModel: ResolveViewModel,
    scrollBehavior: TopAppBarScrollBehavior,
    state: ResolveUiState,
    link: String,
    onLinkChange: (String) -> Unit,
    pwd: String,
    onPwdChange: (String) -> Unit,
    onClearLink: () -> Unit,
    onClearPwd: () -> Unit,
    /** 打开「教程引导」弹窗（百度链路已下线，所有入口都走它） */
    onShowTutorialGuide: () -> Unit,
    /** 主页快捷方式数据（已添加到主页的收藏） */
    homeBookmarks: List<BookmarkEntity>,
    /** 点击快捷方式：直接解析该收藏链接 */
    onOpenShortcut: (BookmarkEntity) -> Unit,
    /** 打开收藏页管理快捷方式 */
    onOpenBookmarks: () -> Unit,
    /** 长按快捷方式确认后从主页移除 */
    onRemoveShortcut: (BookmarkEntity) -> Unit,
    /** 最近下载任务（下载页同一份数据） */
    recentDownloads: List<DownloadTaskEntity>,
    /** 切到下载页 */
    onOpenDownloads: () -> Unit,
    /** 首页公告行数据（同 ResolveScreen 同名参数） */
    announcementTitle: String?,
    announcementUnread: Int,
    onOpenAnnouncements: () -> Unit,
    /** 公益解析通道 ViewModel（首页内联渲染通道按钮与解析结果） */
    publicParseViewModel: PublicParseViewModel?,
    /** 首页统计条数据（同 ResolveScreen 同名参数） */
    todayDownloads: Int,
    activeDownloads: Int,
    completedDownloads: Int
) {
    // 公益通道解析时也要让「开始解析」转圈（否则点完像是没反应）
    val isLoading = state is ResolveUiState.Loading || (publicParseViewModel?.isBusy == true)

    val isBaiduLink = remember(link) {
        ShareLinkParser.parse(link)?.platform == SharePlatform.BAIDU
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = TshinSpace.gutter)
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(TshinSpace.l)
    ) {
        // ---------- 居中 Hero：黑 logo 块 + TsinhoLink + 一句话定位（去 AI 味版，无胶囊装饰） ----------
        HomeHero()

        // ---------- 输入卡：白卡 + 1px 发丝分隔，链接输入与提取码同属一个视觉单元 ----------
        TshinCard(contentPadding = 0.dp) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                // 链接输入：无边框 BasicTextField，占位文案常驻灰字
                BasicTextField(
                    value = link,
                    onValueChange = onLinkChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 76.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (link.isEmpty()) {
                                    Text(
                                        text = "粘贴分享链接或包含链接的文本",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.padding(top = 1.dp)
                                    )
                                }
                                inner()
                            }
                            if (link.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "清空链接",
                                    modifier = Modifier
                                        .padding(start = 8.dp, top = 3.dp)
                                        .size(16.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .clickable(onClick = onClearLink),
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                // 提取码（自动识别，可手动修改）
                BasicTextField(
                    value = pwd,
                    onValueChange = onPwdChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (pwd.isEmpty()) {
                                Text(
                                    text = "提取码（自动识别，可手动修改）",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                )
                            }
                            inner()
                        }
                    }
                )
            }

            // 主按钮：整卡底部通栏，禁用时中性灰（与 MoePal 的「开始解析」一致）
            Box(modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp)) {
                TshinPrimaryButton(
                    text = "开始解析",
                    loading = isLoading,
                    loadingText = "解析中…",
                    enabled = link.isNotBlank(),
                    onClick = {
                        if (isBaiduLink) {
                            // ★ 百度链路在工具内已下线：登个人号会被判第三方调用（限速/封号），
                            //   所以这里不解析，直接引导去看教程（商家共享会员账号，不限速）
                            onShowTutorialGuide()
                        } else {
                            // 统一入口：先试视频、再试 GitHub / 网盘（分流在 ViewModel 内完成）
                            viewModel.startVideoResolve(link, pwd)
                        }
                    }
                )
            }
        }

        // ---------- 百度链接：工具内不再提供解析通道，只留教程入口 ----------
        // 原来这里是「官方 / 通道1 / 通道2」三选一。已按用户要求全部下线：
        // 通道1 站点接口返回 405、通道2 时好时坏，官方链路会被百度判第三方调用（限速甚至封号）。
        // 现在主推「看教程 → 用商家共享会员账号」，这里只摆一个入口卡片。
        if (isBaiduLink) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onShowTutorialGuide() },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "百度网盘 · 先看教程再下载",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "点击查看新的百度不限速下载教程",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // ---------- 公告行：最新一条公告标题（铃铛 + 标题 + 未读数），点进公告页 ----------
        if (announcementTitle != null) {
            AnnouncementRow(
                title = announcementTitle,
                unread = announcementUnread,
                onClick = onOpenAnnouncements
            )
        }

        // ---------- 统计条：今日下载 / 进行中 / 已完成（真实下载数据，纯文字无装饰） ----------
        HomeStatRow(
            today = todayDownloads,
            active = activeDownloads,
            done = completedDownloads
        )

        RecentDownloadsSection(recentDownloads, onOpenDownloads)

        if (state is ResolveUiState.Error) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(TshinRadius.card),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // 主页快捷方式区块已按用户要求移除（收藏页「添加到主页」功能保留，只是首页不再展示）
    }
}

/** 最近解析（= 下载记录，取最近 5 条）；点击任意条目或「查看全部」都切到下载页 */
@Composable
private fun RecentDownloadsSection(
    tasks: List<DownloadTaskEntity>,
    onOpenDownloads: () -> Unit
) {
    if (tasks.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        TshinSectionHeader(title = "最近解析") {
            Text(
                text = "查看全部",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(TshinRadius.pill))
                    .clickable(onClick = onOpenDownloads)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        TshinCard(contentPadding = 0.dp) {
            tasks.forEachIndexed { index, task ->
                val isVideo = task.fileName.substringAfterLast('.', "").lowercase() in VIDEO_FILE_EXTENSIONS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDownloads)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TshinIconTile(
                        icon = if (isVideo) {
                            Icons.Outlined.PlayCircleOutline
                        } else {
                            Icons.Outlined.InsertDriveFile
                        },
                        size = 38.dp,
                        iconSize = 18.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.fileName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = listOfNotNull(
                                platformLabelOf(task.platform),
                                formatSize(task.totalSize).takeIf { task.totalSize > 0 },
                                relativeTime(task.createTime)
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    TshinChevron()
                }
                if (index != tasks.lastIndex) {
                    TshinRowDivider(startInset = 60.dp)
                }
            }
        }
    }
}

/** 判断「最近解析」图标用视频还是文件：只认常见视频后缀，其余一律当文件 */
private val VIDEO_FILE_EXTENSIONS = setOf("mp4", "mkv", "mov", "avi", "flv", "ts", "webm", "m4v")

/** 下载任务的平台标识（DownloadPlatform 常量，小写）→ 中文简称 */
private fun platformLabelOf(platform: String): String? = when (platform) {
    DownloadPlatform.QUARK -> "夸克"
    DownloadPlatform.UC -> "UC"
    DownloadPlatform.XUNLEI -> "迅雷"
    DownloadPlatform.BAIDU -> "百度"
    DownloadPlatform.C139 -> "139"
    DownloadPlatform.PAN123 -> "123"
    DownloadPlatform.PAN115 -> "115"
    DownloadPlatform.GUANGYA -> "光鸭"
    DownloadPlatform.LANZOU -> "蓝奏云"
    DownloadPlatform.ILANZOU -> "蓝奏云优享版"
    DownloadPlatform.MAGNET -> "磁力"
    DownloadPlatform.GITHUB -> "GitHub"
    DownloadPlatform.VIDEO -> "视频"
    else -> null
}

/** 相对时间：刚刚 / N 分钟前 / N 小时前 / N 天前，超过一周显示月-日 */
private fun relativeTime(millis: Long): String {
    if (millis <= 0L) return ""
    val diff = System.currentTimeMillis() - millis
    return when {
        diff < 60_000L -> "刚刚"
        diff < 3_600_000L -> "${diff / 60_000L} 分钟前"
        diff < 86_400_000L -> "${diff / 3_600_000L} 小时前"
        diff < 7 * 86_400_000L -> "${diff / 86_400_000L} 天前"
        else -> java.text.SimpleDateFormat("MM-dd", java.util.Locale.getDefault())
            .format(java.util.Date(millis))
    }
}

/** 卡内输入框：容器与指示线全透明，只留文字，视觉上融进外面的白卡 */
@Composable
private fun transparentFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    errorContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent
)

/**
 * 首页 Hero：居中黑 logo 块 + 应用名 + 一句话定位。
 * 去装饰：没有胶囊、没有渐变、没有光 —— 品牌感靠 logo 和字号本身。
 */
@Composable
private fun HomeHero() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(R.drawable.icon2),
            contentDescription = "TsinhoLink",
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(15.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "TsinhoLink",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = "粘贴链接，解析即下",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 首页公告行：铃铛小块 + 「公告」粗标 + 最新标题（单行省略）+ 未读徽标 + 箭头，整行可点 */
@Composable
private fun AnnouncementRow(
    title: String,
    unread: Int,
    onClick: () -> Unit
) {
    TshinCard(contentPadding = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TshinIconTile(
                icon = Icons.Outlined.Notifications,
                size = 30.dp,
                iconSize = 15.dp,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "公告",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (unread > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(TshinRadius.pill),
                    color = MaterialTheme.colorScheme.error
                ) {
                    Text(
                        text = if (unread > 99) "99+" else unread.toString(),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onError
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            TshinChevron()
        }
    }
}

/** 首页统计条：三格纯文字（数值 + 灰色小标签），格间发丝线，无任何装饰 */
@Composable
private fun HomeStatRow(
    today: Int,
    active: Int,
    done: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(TshinRadius.card),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(modifier = Modifier.padding(vertical = 12.dp)) {
            listOf(
                today.toString() to "今日下载",
                active.toString() to "进行中",
                done.toString() to "已完成"
            ).forEachIndexed { index, (value, label) ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(30.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** 主页快捷方式列数（4 列在窄屏也能放下两字标题，观感贴近桌面图标网格） */
private const val HOME_SHORTCUT_COLUMNS = 4

/**
 * 主页快捷方式区块：展示已「添加到主页」的收藏链接。
 *
 * 外层已是 verticalScroll，这里不能用 LazyVerticalGrid（同方向嵌套滚动会崩），
 * 因此用 chunked 手写行网格，末行用 Spacer 占位保证每个格子等宽。
 */
@Composable
private fun HomeShortcutsSection(
    bookmarks: List<BookmarkEntity>,
    onOpen: (BookmarkEntity) -> Unit,
    onOpenBookmarks: () -> Unit,
    onRemove: (BookmarkEntity) -> Unit
) {
    // 待确认移除的快捷方式（长按触发，避免误触直接消失）
    var removing by remember { mutableStateOf<BookmarkEntity?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        TshinSectionHeader(title = "快捷方式") {
            Text(
                text = "管理",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(TshinRadius.pill))
                    .clickable(onClick = onOpenBookmarks)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (bookmarks.isEmpty()) {
            // 空态：引导到收藏页添加，避免这里只剩一片空白
            TshinEmptyHint(
                icon = Icons.Outlined.AddToHomeScreen,
                title = "还没有主页快捷方式",
                description = "在「收藏网盘链接」页长按一条收藏 → 添加到主页"
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                bookmarks.chunked(HOME_SHORTCUT_COLUMNS).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowItems.forEach { bookmark ->
                            HomeShortcutTile(
                                bookmark = bookmark,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpen(bookmark) },
                                onLongClick = { removing = bookmark }
                            )
                        }
                        // 末行不足一列时补空位，保证每个格子宽度一致
                        repeat(HOME_SHORTCUT_COLUMNS - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    removing?.let { bookmark ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("从主页移除") },
            text = {
                Text(
                    text = "「${bookmark.title.ifBlank { bookmark.link }}」将不再显示在主页快捷方式中",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemove(bookmark)
                        removing = null
                    }
                ) {
                    Text(text = "移除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { removing = null }) {
                    Text(text = "取消")
                }
            }
        )
    }
}

/** 主页快捷方式单个瓦片：圆角色块（平台简称）+ 标题，长按移除 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeShortcutTile(
    bookmark: BookmarkEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            val label = homeTileLabel(bookmark)
            if (label.isEmpty()) {
                Icon(
                    imageVector = Icons.Outlined.Link,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    text = label,
                    // 字越多字号越小：4 个字（自定义上限）也能塞进 48dp 方块
                    style = when {
                        label.length <= 2 -> MaterialTheme.typography.titleMedium
                        label.length == 3 -> MaterialTheme.typography.labelLarge
                        else -> MaterialTheme.typography.labelSmall
                    },
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        FileNameText(
            text = bookmark.title.ifBlank { bookmark.link },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            textAlign = TextAlign.Center
        )
    }
}

/** 快捷方式色块最多显示几个字（标题截断、自定义文字都受它约束） */
internal const val HOME_LABEL_MAX_LENGTH = 4

/**
 * 快捷方式色块文字：自定义文字 > 标题前几个字 > 平台简称（标题为空时的兜底）。
 * 返回空串表示没有可显示的文字，调用处退回通用链接图标。
 * 收藏页的「自定义图标文字」弹窗也用它做占位提示，保证"自动文字"只有一个实现。
 */
internal fun homeTileLabel(bookmark: BookmarkEntity): String {
    val custom = bookmark.homeLabel.trim()
    if (custom.isNotEmpty()) return custom.take(HOME_LABEL_MAX_LENGTH)
    val title = bookmark.title.trim()
    if (title.isNotEmpty()) return title.take(HOME_LABEL_MAX_LENGTH)
    return (platformShortLabel(bookmark.platform) ?: "").take(HOME_LABEL_MAX_LENGTH)
}

/** 平台简称（色块兜底文字）；未知平台返回 null，调用处退回通用链接图标 */
private fun platformShortLabel(platform: String): String? = when (platform) {
    "QUARK" -> "夸克"
    "UC" -> "UC"
    "XUNLEI" -> "迅雷"
    "BAIDU" -> "百度"
    "C139" -> "139"
    "PAN123" -> "123"
    "PAN115" -> "115"
    "GUANGYA" -> "光鸭"
    "ILANZOU" -> "优享"
    "LANZOU" -> "蓝奏"
    "GITHUB" -> "GitHub"
    else -> null
}

/** 全屏加载中（进入文件夹/解析中展示，避免闪回输入页） */
@Composable
private fun LoadingContent() {
    // 解析耗时无法精确得知（抖音要跑 acrawler 挑战 + 挂载页面，5~15 秒都正常），
    // 所以用「渐近进度」：起步快、越接近 90% 越慢，最后停在 92% 等结果。
    // 目的是让用户看到「在动」，而不是盯着一个不动的圈怀疑卡死。
    var progress by remember { mutableFloatStateOf(0.06f) }
    LaunchedEffect(Unit) {
        while (progress < 0.92f) {
            delay(180)
            // 剩余空间越小，增量越小（0.06 * 剩余），避免 10 秒就走满 99%
            progress += (0.92f - progress) * 0.055f
        }
    }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 40.dp)
        ) {
            YunXLoading(modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "正在解析… ${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "抖音等平台需要先跑完页面校验，通常 5~15 秒",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 安全读取剪贴板最新文本；失败返回 null（部分 ROM 可能限制剪贴板访问） */
private fun readClipboardSafely(context: Context): String? = runCatching {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.primaryClip
        ?.takeIf { it.itemCount > 0 }
        ?.getItemAt(0)
        ?.coerceToText(context)
        ?.toString()
}.getOrNull()

/** 剪贴板分享链接提示卡片：检测到分享链接时，询问是否粘贴解析 */
@Composable
private fun ClipboardSuggestCard(
    platformName: String,
    /** 平台 Logo；识别不出平台时为 null，退回原来的链接图标 */
    @DrawableRes platformLogo: Int?,
    onPaste: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (platformLogo != null) {
                    Image(
                        painter = painterResource(platformLogo),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Link,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "检测到 $platformName 分享链接",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "是否粘贴到解析框并开始解析？",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("忽略", color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Button(
                    onClick = onPaste,
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("粘贴并解析")
                }
            }
        }
    }
}
/**
 * GitHub 文件徽章：紧凑彩色标签。
 * 最新=绿、预发布=橙、草稿=灰、其余（Fork/语言）=中性次要色。
 */
@Composable
private fun GitHubBadge(label: String) {
    val (bg, fg) = when (label) {
        "最新" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        "预发布" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        "草稿" -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Box(
        modifier = Modifier
            .background(bg, shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg
        )
    }
}

/**
 * README 预处理：把 Markdown 中的相对链接/相对图片补全为绝对 URL。
 * - [text](./x) / [text](x) → https://github.com/{owner}/{repo}/blob/{branch}/x
 * - ![alt](./img.png) / ![alt](img.png) → https://raw.githubusercontent.com/{owner}/{repo}/{branch}/img.png
 * - http(s)/mailto 开头的绝对 URL 不动。
 */
private fun preprocessReadme(md: String, owner: String, repo: String, branch: String): String {
    val blobBase = "https://github.com/$owner/$repo/blob/$branch/"
    val rawBase = "https://raw.githubusercontent.com/$owner/$repo/$branch/"
    // 图片 ![alt](url)
    var out = Regex("!\\[([^]]*)\\]\\(([^)]+)\\)").replace(md) { m ->
        val alt = m.groupValues[1]
        val url = m.groupValues[2].trim()
        val resolved = resolveRel(rawBase, url)
        "![$alt]($resolved)"
    }
    // 普通链接 [text](url)（排除已处理的图片）
    out = Regex("(?<!!)\\[([^]]+)\\]\\(([^)]+)\\)").replace(out) { m ->
        val label = m.groupValues[1]
        val url = m.groupValues[2].trim()
        val resolved = resolveRel(blobBase, url)
        "[$label]($resolved)"
    }
    return out
}

/**
 * 把 README 相对链接补全为绝对 URL。
 * - 绝对 URL（http/https/mailto）原样返回；
 * - 相对路径用 URI.resolve 处理 `./`、`../`（上溯目录），避免 `../` 被当作普通路径段拼错。
 */
private fun resolveRel(base: String, rel: String): String {
    if (rel.startsWith("http://") || rel.startsWith("https://") || rel.startsWith("mailto:")) return rel
    // 含转义括号的链接（如 [a](b\(c\))）按原样保留，不做路径补全，避免被错误补全
    if (rel.contains('\\')) return rel
    return runCatching { java.net.URI(base).resolve(rel).toString() }.getOrDefault(base + rel)
}
// 教程地址已集中到 ui/components/TutorialGuideDialog.kt（两处入口共用）

/** 通道选项卡片（「官方 / 通道1 / 通道2」——选中的高亮，仅切换选项，不触发解析） */
@Composable
private fun ChannelChoiceCard(
    label: String,
    hint: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // 选中态用颜色动画过渡：原来瞬间跳变，观感生硬（用户报"通道没有动效"）
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "channelChoiceBg"
    )
    val fg by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "channelChoiceFg"
    )
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = if (selected) "使用中" else hint,
                style = MaterialTheme.typography.bodySmall,
                color = fg
            )
        }
    }
}

/** 公益通道缺密码时的输入弹框（各通道取密码方式不同，文案走 channel.passwordHint） */
@Composable
private fun PublicParsePasswordDialog(viewModel: PublicParseViewModel) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    AlertDialog(
        onDismissRequest = { viewModel.clearResult() },
        icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
        title = { Text("这个通道需要解析密码") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (viewModel.channel.passwordHint.isNotBlank()) {
                    Text(
                        viewModel.channel.passwordHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "填一次、验证通过后会自动共享给其他人复用。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = viewModel.parsePasswordInput,
                    onValueChange = { viewModel.parsePasswordInput = it },
                    label = { Text("解析密码") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                if (viewModel.channel.passwordUrl.isNotBlank()) {
                    TextButton(
                        onClick = {
                            val intent = android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(viewModel.channel.passwordUrl)
                            )
                            runCatching { ctx.startActivity(intent) }
                        }
                    ) { Text("打开获取密码页") }
                }
                viewModel.error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            // 解析中禁用，避免连点并发打爆站点配额
            TextButton(onClick = { viewModel.parse() }, enabled = !viewModel.isBusy) {
                Text(if (viewModel.isBusy) "解析中…" else "提交并解析")
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.clearResult() }) { Text("取消") }
        }
    )
}
