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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tsinho.link.data.db.BaiduAccountEntity
import com.tsinho.link.data.db.C139AccountEntity
import com.tsinho.link.data.db.GuangYaAccountEntity
import com.tsinho.link.data.db.ILanzouAccountEntity
import com.tsinho.link.data.db.LanzouAccountEntity
import com.tsinho.link.data.db.Pan115AccountEntity
import com.tsinho.link.data.db.Pan123AccountEntity
import com.tsinho.link.data.db.QuarkAccountEntity
import com.tsinho.link.data.db.UCAccountEntity
import com.tsinho.link.data.db.XunleiAccountEntity
import com.tsinho.link.data.db.VideoAccountEntity
import com.tsinho.link.data.download.DownloadPlatform
import com.tsinho.link.data.network.model.QuotaInfo
import com.tsinho.link.data.network.video.VideoPlatform
import com.tsinho.link.ui.viewmodel.BaiduCloudViewModel
import com.tsinho.link.ui.viewmodel.C139CloudViewModel
import com.tsinho.link.ui.viewmodel.DriveQuotaViewModel
import com.tsinho.link.ui.viewmodel.GuangYaCloudViewModel
import com.tsinho.link.ui.viewmodel.ILanzouCloudViewModel
import com.tsinho.link.ui.viewmodel.LanzouCloudViewModel
import com.tsinho.link.ui.viewmodel.MultiAccountViewModel
import com.tsinho.link.ui.viewmodel.Pan115CloudViewModel
import com.tsinho.link.ui.viewmodel.Pan123CloudViewModel
import com.tsinho.link.ui.viewmodel.QuarkCloudViewModel
import com.tsinho.link.ui.viewmodel.UCCoudViewModel
import com.tsinho.link.ui.viewmodel.XunleiCloudViewModel
import com.tsinho.link.ui.components.YunXWavyProgress
import com.tsinho.link.ui.items.drivePlatformLogoRes
import com.tsinho.link.ui.theme.effectsDefault
import com.tsinho.link.ui.theme.effectsFast
import com.tsinho.link.ui.theme.spatialDefault
import com.tsinho.link.ui.theme.spatialFast
import com.tsinho.link.ui.theme.TshinRowDivider
import com.tsinho.link.ui.theme.TshinChevron
import com.tsinho.link.ui.theme.TshinRadius
import com.tsinho.link.ui.theme.TshinSpace
import com.tsinho.link.ui.theme.TshinSectionHeader

/**
 * 网盘账号展示模型。
 * TODO: 迅雷 / UC 后续接入 cookie 登录后，isLoggedIn 由真实登录态驱动。
 */
private data class DriveAccount(
    val id: String,
    val name: String,
    val description: String,
    val avatarText: String,
    val isLoggedIn: Boolean = false
)

/**
 * 账号页（原「网盘」页）：
 * - 上半区「网盘账号」：夸克未登录点击进入登录页；已登录时副标题显示昵称，点击弹出账号信息底部弹窗；
 * - 下半区「视频解析」：列出全部视频平台的登录态（见 [VideoAccountSection]），需要登录的平台可登录 / 管理账号。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriveScreen(
    scrollBehavior: TopAppBarScrollBehavior,
    quarkAccount: QuarkAccountEntity?,
    ucAccount: UCAccountEntity?,
    xunleiAccount: XunleiAccountEntity?,
    baiduAccount: BaiduAccountEntity?,
    c139Account: C139AccountEntity?,
    pan123Account: Pan123AccountEntity?,
    pan115Account: Pan115AccountEntity?,
    guangyaAccount: GuangYaAccountEntity?,
    ilanzouAccount: ILanzouAccountEntity?,
    lanzouAccount: LanzouAccountEntity?,
    /** 夸克云盘浏览 ViewModel（网盘 Tab 内切换展示，非全屏） */
    quarkCloudViewModel: QuarkCloudViewModel,
    /** UC 网盘云盘浏览 ViewModel */
    ucCloudViewModel: UCCoudViewModel,
    /** 迅雷网盘云盘浏览 ViewModel */
    xunleiCloudViewModel: XunleiCloudViewModel,
    /** 百度网盘云盘浏览 ViewModel */
    baiduCloudViewModel: BaiduCloudViewModel,
    /** 139 网盘云盘浏览 ViewModel */
    c139CloudViewModel: C139CloudViewModel,
    /** 123 云盘浏览 ViewModel */
    pan123CloudViewModel: Pan123CloudViewModel,
    /** 115 网盘浏览 ViewModel */
    pan115CloudViewModel: Pan115CloudViewModel,
    /** 光鸭云盘浏览 ViewModel */
    guangyaCloudViewModel: GuangYaCloudViewModel,
    /** 蓝奏云优享版浏览 ViewModel */
    ilanzouCloudViewModel: ILanzouCloudViewModel,
    /** 蓝奏云浏览 ViewModel */
    lanzouCloudViewModel: LanzouCloudViewModel,
    /** 网盘空间详情 ViewModel（顶部空间总览） */
    driveQuotaViewModel: DriveQuotaViewModel,
    /** 多账号（列表 / 设主账号 / 改备注 / 退出）：10 个平台的账号弹窗共用 */
    multiAccountViewModel: MultiAccountViewModel,
    onQuarkLogin: () -> Unit,
    /** 账号弹窗里「添加账号」：复用该平台原来的登录入口（参数为平台标识） */
    onAddAccount: (String) -> Unit,
    /** 夸克云盘下载入队后切换到「下载」Tab */
    onDownloadStarted: () -> Unit = {},
    onUCLogin: () -> Unit,
    onXunleiLogin: () -> Unit,
    onBaiduLogin: () -> Unit,
    onC139Login: () -> Unit,
    onPan123Login: () -> Unit,
    onPan115Login: () -> Unit,
    onGuangYaLogin: () -> Unit,
    onILanzouLogin: () -> Unit,
    onLanzouLogin: () -> Unit,
    /** 是否已配置 GitHub Token（控制 GitHub 卡片副标题与登录态样式） */
    githubHasToken: Boolean = false,
    /** 点击 GitHub 卡片：已配置 Token 时进入「我的主页」（账号仓库浏览）；未配置时打开 Token 管理弹窗 */
    onGitHubTokenClick: () -> Unit = {},
    /** 已配置 Token 时点击卡片主体：进入当前 Token 账号的仓库列表 */
    onGitHubBrowseHome: () -> Unit = {},
    /** 「更多」菜单中清除 Token（二次确认后回调） */
    onGitHubClearToken: () -> Unit = {},
    /** 视频平台登录态（platform → 当前账号）：驱动「视频解析」区的状态与右侧按钮 */
    videoLoginState: Map<VideoPlatform, VideoAccountEntity> = emptyMap(),
    /** 全部平台的视频账号：用于「共 N 个账号」统计与账号弹窗列表 */
    videoAccounts: List<VideoAccountEntity> = emptyList(),
    /** 需要登录的视频平台点「登录」：上层打开该平台的登录页（普通登录，覆盖当前账号） */
    onVideoLogin: (VideoPlatform) -> Unit = {},
    /** 视频账号弹窗「添加账号」：上层打开登录页并让它落成新的一行 */
    onVideoAddAccount: (VideoPlatform) -> Unit = {},
    /** 视频账号弹窗操作：设为主账号 / 改备注 / 退出该账号 / 退出该平台全部账号 */
    onVideoSetPrimary: (VideoPlatform, String) -> Unit = { _, _ -> },
    onVideoRename: (String, String) -> Unit = { _, _ -> },
    onVideoRemove: (String) -> Unit = {},
    onVideoRemoveAll: (VideoPlatform) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showQuarkSheet by remember { mutableStateOf(false) }
    var showUCSheet by remember { mutableStateOf(false) }
    var showXunleiSheet by remember { mutableStateOf(false) }
    var showBaiduSheet by remember { mutableStateOf(false) }
    var showC139Sheet by remember { mutableStateOf(false) }
    var showPan123Sheet by remember { mutableStateOf(false) }
    var showPan115Sheet by remember { mutableStateOf(false) }
    var showGuangYaSheet by remember { mutableStateOf(false) }
    var showILanzouSheet by remember { mutableStateOf(false) }
    var showLanzouSheet by remember { mutableStateOf(false) }
    // GitHub 卡片「更多」菜单（浏览主页 / 配置 Token / 清除 Token）
    var showGitHubSheet by remember { mutableStateOf(false) }
    // 视频平台账号弹窗：需要登录且已登录的平台点「管理」时记录平台（null = 不展示）
    var showVideoSheet by remember { mutableStateOf<VideoPlatform?>(null) }
    // 夸克云盘浏览：网盘 Tab 内切换（非全屏），切 Tab 再回来仍保留
    var showCloud by rememberSaveable { mutableStateOf(false) }
    // UC 网盘云盘浏览：网盘 Tab 内切换（非全屏）
    var showUCCloud by rememberSaveable { mutableStateOf(false) }
    // 迅雷网盘云盘浏览：网盘 Tab 内切换（非全屏）
    var showXunleiCloud by rememberSaveable { mutableStateOf(false) }
    // 百度网盘云盘浏览：网盘 Tab 内切换（非全屏）
    var showBaiduCloud by rememberSaveable { mutableStateOf(false) }
    // 139 网盘云盘浏览：网盘 Tab 内切换（非全屏）
    var showC139Cloud by rememberSaveable { mutableStateOf(false) }
    // 123 云盘浏览：网盘 Tab 内切换（非全屏）
    var showPan123Cloud by rememberSaveable { mutableStateOf(false) }
    // 115 网盘浏览：网盘 Tab 内切换（非全屏）
    var showPan115Cloud by rememberSaveable { mutableStateOf(false) }
    // 光鸭云盘浏览：网盘 Tab 内切换（非全屏）
    var showGuangYaCloud by rememberSaveable { mutableStateOf(false) }
    // 蓝奏云优享版浏览：网盘 Tab 内切换（非全屏）
    var showILanzouCloud by rememberSaveable { mutableStateOf(false) }
    // 蓝奏云浏览：网盘 Tab 内切换（非全屏）
    var showLanzouCloud by rememberSaveable { mutableStateOf(false) }

    // 夸克：登录态由数据库驱动；已登录则副标题显示昵称
    val quark = DriveAccount(
        id = "quark",
        name = "夸克网盘",
        description = quarkAccount?.nickname ?: "未登录 · 点按登录",
        avatarText = "夸",
        isLoggedIn = quarkAccount != null
    )
    val uc = DriveAccount(
        id = "uc",
        name = "UC网盘",
        description = ucAccount?.nickname ?: "未登录 · 点按登录",
        avatarText = "UC",
        isLoggedIn = ucAccount != null
    )
    val xunlei = DriveAccount(
        id = "xunlei",
        name = "迅雷网盘",
        description = xunleiAccount?.nickname ?: "未登录 · 点按登录",
        avatarText = "迅",
        isLoggedIn = xunleiAccount != null
    )
    val baidu = DriveAccount(
        id = "baidu",
        name = "百度网盘",
        description = baiduAccount?.nickname ?: "未登录 · 点按登录",
        avatarText = "度",
        isLoggedIn = baiduAccount != null
    )
    val c139 = DriveAccount(
        id = "c139",
        name = "139网盘",
        description = c139Account?.nickname ?: "未登录 · 点按登录",
        avatarText = "139",
        isLoggedIn = c139Account != null
    )
    val pan123 = DriveAccount(
        id = "pan123",
        name = "123云盘",
        description = pan123Account?.nickname ?: "未登录 · 点按登录",
        avatarText = "123",
        isLoggedIn = pan123Account != null
    )
    val pan115 = DriveAccount(
        id = "pan115",
        name = "115网盘",
        description = pan115Account?.nickname ?: "未登录 · 点按登录",
        avatarText = "115",
        isLoggedIn = pan115Account != null
    )
    val guangya = DriveAccount(
        id = "guangya",
        name = "光鸭云盘",
        description = guangyaAccount?.nickname ?: "未登录 · 点按登录",
        avatarText = "光",
        isLoggedIn = guangyaAccount != null
    )
    val ilanzou = DriveAccount(
        id = "ilanzou",
        name = "蓝奏云优享版",
        description = ilanzouAccount?.nickname?.let { maskAccount(it) } ?: "未登录 · 点按登录",
        avatarText = "蓝优",
        isLoggedIn = ilanzouAccount != null
    )
    val lanzou = DriveAccount(
        id = "lanzou",
        name = "蓝奏云",
        description = lanzouAccount?.nickname?.let { maskAccount(it) } ?: "未登录 · 点按登录",
        avatarText = "蓝",
        isLoggedIn = lanzouAccount != null
    )
    // GitHub：把 GitHub 当网盘浏览下载；此处仅做 Token 管理（提升 API 限额），浏览入口在解析页
    val github = DriveAccount(
        id = "github",
        name = "GitHub",
        description = if (githubHasToken) "已配置 Token" else "点击配置 Token",
        avatarText = "GH",
        isLoggedIn = githubHasToken
    )
    val others = remember {
        emptyList<DriveAccount>()
    }

    // 进入网盘页加载空间详情（仅已登录平台）
    LaunchedEffect(Unit) {
        driveQuotaViewModel.loadAll()
    }
    // 下拉刷新状态：绑定空间配额加载中状态
    val isRefreshing by driveQuotaViewModel.loading.collectAsState()

    // 账号列表 ↔ 夸克云盘 ↔ UC 云盘 ↔ 迅雷云盘 ↔ 百度云盘 ↔ 139 云盘 ↔ 123 云盘：平滑过渡（淡入 + 轻微缩放，不僵硬）
    AnimatedContent(
        targetState = when {
            showCloud -> 1
            showUCCloud -> 2
            showXunleiCloud -> 3
            showBaiduCloud -> 4
            showC139Cloud -> 5
            showPan123Cloud -> 6
            showPan115Cloud -> 7
            showGuangYaCloud -> 8
            showILanzouCloud -> 9
            showLanzouCloud -> 10
            else -> 0
        },
        transitionSpec = {
            (fadeIn(effectsDefault()) + scaleIn(spatialDefault(), initialScale = 0.98f))
                .togetherWith(fadeOut(effectsFast()) + scaleOut(spatialFast(), targetScale = 0.98f))
        },
        label = "driveContent"
    ) { target ->
        when (target) {
            1 -> CloudDriveScreen(
                viewModel = quarkCloudViewModel,
                scrollBehavior = scrollBehavior,
                onExit = { showCloud = false },
                onDownloadStarted = onDownloadStarted
            )
            2 -> UCCoudScreen(
            viewModel = ucCloudViewModel,
            scrollBehavior = scrollBehavior,
            onExit = { showUCCloud = false },
            onDownloadStarted = onDownloadStarted
        )
        3 -> XunleiCloudScreen(
            viewModel = xunleiCloudViewModel,
            scrollBehavior = scrollBehavior,
            onExit = { showXunleiCloud = false },
            onDownloadStarted = onDownloadStarted
        )
        4 -> BaiduCloudScreen(
            viewModel = baiduCloudViewModel,
            scrollBehavior = scrollBehavior,
            onExit = { showBaiduCloud = false },
            onDownloadStarted = onDownloadStarted
        )
        5 -> C139CloudScreen(
            viewModel = c139CloudViewModel,
            scrollBehavior = scrollBehavior,
            onExit = { showC139Cloud = false },
            onDownloadStarted = onDownloadStarted
        )
        6 -> Pan123CloudScreen(
            viewModel = pan123CloudViewModel,
            scrollBehavior = scrollBehavior,
            onExit = { showPan123Cloud = false },
            onDownloadStarted = onDownloadStarted
        )
        7 -> Pan115CloudScreen(
            viewModel = pan115CloudViewModel,
            scrollBehavior = scrollBehavior,
            onExit = { showPan115Cloud = false },
            onDownloadStarted = onDownloadStarted
        )
        8 -> GuangYaCloudScreen(
            viewModel = guangyaCloudViewModel,
            scrollBehavior = scrollBehavior,
            onExit = { showGuangYaCloud = false },
            onDownloadStarted = onDownloadStarted
        )
        9 -> ILanzouCloudScreen(
            viewModel = ilanzouCloudViewModel,
            scrollBehavior = scrollBehavior,
            onExit = { showILanzouCloud = false },
            onDownloadStarted = onDownloadStarted
        )
        10 -> LanzouCloudScreen(
            viewModel = lanzouCloudViewModel,
            scrollBehavior = scrollBehavior,
            onExit = { showLanzouCloud = false },
            onDownloadStarted = onDownloadStarted
        )
            else -> PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { driveQuotaViewModel.loadAll() },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = TshinSpace.gutter,
                    end = TshinSpace.gutter,
                    top = 8.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(bottom = 4.dp)) {
                        TshinSectionHeader(title = "网盘账号")
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "登录后自动携带凭证解析与下载",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 11.dp)
                        )
                    }
                }
                // 网盘账号：整组一张白卡（首尾圆角 + 行间发丝线），不再是一行一张小卡。
                // 这是用户明确认可的那一版版式（对照稿里的「账号」页）。
                item(key = "drive_group") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(TshinRadius.card),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column {
                            DriveAccountCard(
                                account = quark,
                                quota = driveQuotaViewModel.quarkQuota.collectAsState().value,
                                onClick = if (quark.isLoggedIn) {
                                    { showCloud = true }
                                } else {
                                    onQuarkLogin
                                },
                                onMoreClick = if (quark.isLoggedIn) {
                                    { showQuarkSheet = true }
                                } else {
                                    null
                                },
                                bare = true
                            )
                            TshinRowDivider(startInset = 72.dp)
                            DriveAccountCard(
                                account = uc,
                                quota = driveQuotaViewModel.ucQuota.collectAsState().value,
                                onClick = if (uc.isLoggedIn) {
                                    { showUCCloud = true }
                                } else {
                                    onUCLogin
                                },
                                onMoreClick = if (uc.isLoggedIn) {
                                    { showUCSheet = true }
                                } else {
                                    null
                                },
                                bare = true
                            )
                            TshinRowDivider(startInset = 72.dp)
                            DriveAccountCard(
                                account = xunlei,
                                quota = driveQuotaViewModel.xunleiQuota.collectAsState().value,
                                onClick = if (xunlei.isLoggedIn) {
                                    { showXunleiCloud = true }
                                } else {
                                    onXunleiLogin
                                },
                                onMoreClick = if (xunlei.isLoggedIn) {
                                    { showXunleiSheet = true }
                                } else {
                                    null
                                },
                                bare = true
                            )
                            TshinRowDivider(startInset = 72.dp)
                            DriveAccountCard(
                                account = baidu,
                                quota = driveQuotaViewModel.baiduQuota.collectAsState().value,
                                onClick = if (baidu.isLoggedIn) {
                                    { showBaiduCloud = true }
                                } else {
                                    onBaiduLogin
                                },
                                onMoreClick = if (baidu.isLoggedIn) {
                                    { showBaiduSheet = true }
                                } else {
                                    null
                                },
                                bare = true
                            )
                            TshinRowDivider(startInset = 72.dp)
                            DriveAccountCard(
                                account = c139,
                                quota = driveQuotaViewModel.c139Quota.collectAsState().value,
                                onClick = if (c139.isLoggedIn) {
                                    { showC139Cloud = true }
                                } else {
                                    onC139Login
                                },
                                onMoreClick = if (c139.isLoggedIn) {
                                    { showC139Sheet = true }
                                } else {
                                    null
                                },
                                bare = true
                            )
                            TshinRowDivider(startInset = 72.dp)
                            DriveAccountCard(
                                account = pan123,
                                quota = driveQuotaViewModel.pan123Quota.collectAsState().value,
                                onClick = if (pan123.isLoggedIn) {
                                    { showPan123Cloud = true }
                                } else {
                                    onPan123Login
                                },
                                onMoreClick = if (pan123.isLoggedIn) {
                                    { showPan123Sheet = true }
                                } else {
                                    null
                                },
                                bare = true
                            )
                            TshinRowDivider(startInset = 72.dp)
                            DriveAccountCard(
                                account = pan115,
                                quota = driveQuotaViewModel.pan115Quota.collectAsState().value,
                                onClick = if (pan115.isLoggedIn) {
                                    { showPan115Cloud = true }
                                } else {
                                    onPan115Login
                                },
                                onMoreClick = if (pan115.isLoggedIn) {
                                    { showPan115Sheet = true }
                                } else {
                                    null
                                },
                                bare = true
                            )
                            TshinRowDivider(startInset = 72.dp)
                            DriveAccountCard(
                                account = guangya,
                                quota = driveQuotaViewModel.guangyaQuota.collectAsState().value,
                                onClick = if (guangya.isLoggedIn) {
                                    { showGuangYaCloud = true }
                                } else {
                                    onGuangYaLogin
                                },
                                onMoreClick = if (guangya.isLoggedIn) {
                                    { showGuangYaSheet = true }
                                } else {
                                    null
                                },
                                bare = true
                            )
                            TshinRowDivider(startInset = 72.dp)
                            DriveAccountCard(
                                account = ilanzou,
                                quota = driveQuotaViewModel.ilanzouQuota.collectAsState().value,
                                onClick = if (ilanzou.isLoggedIn) {
                                    { showILanzouCloud = true }
                                } else {
                                    onILanzouLogin
                                },
                                onMoreClick = if (ilanzou.isLoggedIn) {
                                    { showILanzouSheet = true }
                                } else {
                                    null
                                },
                                bare = true
                            )
                            TshinRowDivider(startInset = 72.dp)
                            DriveAccountCard(
                                account = lanzou,
                                quota = null,
                                onClick = if (lanzou.isLoggedIn) {
                                    { showLanzouCloud = true }
                                } else {
                                    onLanzouLogin
                                },
                                onMoreClick = if (lanzou.isLoggedIn) {
                                    { showLanzouSheet = true }
                                } else {
                                    null
                                },
                                bare = true
                            )
                            TshinRowDivider(startInset = 72.dp)
                            // GitHub：已配置 Token 点击主体进入「我的主页」；未配置打开 Token 弹窗
                            DriveAccountCard(
                                account = github,
                                onClick = if (githubHasToken) onGitHubBrowseHome else onGitHubTokenClick,
                                onMoreClick = if (githubHasToken) { { showGitHubSheet = true } } else null,
                                bare = true
                            )
                            others.forEach { account ->
                                TshinRowDivider(startInset = 72.dp)
                                DriveAccountCard(account = account, bare = true)
                            }
                        }
                    }
                }
                // 视频解析：平台列表与登录态全部由 VideoAccountSection 自己呈现，这里只透传数据与回调
                item(key = "video_section_label") {
                    Column(modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                        TshinSectionHeader(title = "视频解析")
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "抖音、小红书、快手等平台的视频与图集",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 11.dp)
                        )
                    }
                }
                item(key = "video_section") {
                    VideoAccountSection(
                        loginState = videoLoginState,
                        accounts = videoAccounts,
                        onLogin = onVideoLogin,
                        onManage = { showVideoSheet = it }
                    )
                }
            }
            }
        }
    }

    // 已登录夸克：点击卡片弹出账号信息底部弹窗（含多账号管理）
    val quarkAccounts by multiAccountViewModel.accountsOf(DownloadPlatform.QUARK).collectAsState()
    if (showQuarkSheet && quarkAccount != null) {
        QuarkAccountSheet(
            account = quarkAccount,
            accounts = quarkAccounts,
            onSetPrimary = { multiAccountViewModel.setPrimary(DownloadPlatform.QUARK, it) },
            onRename = { id, remark -> multiAccountViewModel.rename(DownloadPlatform.QUARK, id, remark) },
            onRemove = { multiAccountViewModel.remove(DownloadPlatform.QUARK, it) },
            onAddAccount = { onAddAccount(DownloadPlatform.QUARK) },
            onDismiss = { showQuarkSheet = false }
        )
    }

    // 已登录 UC：点击卡片弹出账号信息底部弹窗（含多账号管理）
    val ucAccounts by multiAccountViewModel.accountsOf(DownloadPlatform.UC).collectAsState()
    if (showUCSheet && ucAccount != null) {
        UCAccountSheet(
            account = ucAccount,
            accounts = ucAccounts,
            onSetPrimary = { multiAccountViewModel.setPrimary(DownloadPlatform.UC, it) },
            onRename = { id, remark -> multiAccountViewModel.rename(DownloadPlatform.UC, id, remark) },
            onRemove = { multiAccountViewModel.remove(DownloadPlatform.UC, it) },
            onAddAccount = { onAddAccount(DownloadPlatform.UC) },
            onDismiss = { showUCSheet = false }
        )
    }

    // 已登录迅雷：点击卡片弹出账号信息底部弹窗（含多账号管理）
    val xunleiAccounts by multiAccountViewModel.accountsOf(DownloadPlatform.XUNLEI).collectAsState()
    if (showXunleiSheet && xunleiAccount != null) {
        XunleiAccountSheet(
            account = xunleiAccount,
            accounts = xunleiAccounts,
            onSetPrimary = { multiAccountViewModel.setPrimary(DownloadPlatform.XUNLEI, it) },
            onRename = { id, remark -> multiAccountViewModel.rename(DownloadPlatform.XUNLEI, id, remark) },
            onRemove = { multiAccountViewModel.remove(DownloadPlatform.XUNLEI, it) },
            onAddAccount = { onAddAccount(DownloadPlatform.XUNLEI) },
            onDismiss = { showXunleiSheet = false }
        )
    }

    // 已登录百度：点击卡片弹出账号信息底部弹窗（含多账号管理）
    val baiduAccounts by multiAccountViewModel.accountsOf(DownloadPlatform.BAIDU).collectAsState()
    if (showBaiduSheet && baiduAccount != null) {
        BaiduAccountSheet(
            account = baiduAccount,
            accounts = baiduAccounts,
            onSetPrimary = { multiAccountViewModel.setPrimary(DownloadPlatform.BAIDU, it) },
            onRename = { id, remark -> multiAccountViewModel.rename(DownloadPlatform.BAIDU, id, remark) },
            onRemove = { multiAccountViewModel.remove(DownloadPlatform.BAIDU, it) },
            onAddAccount = { onAddAccount(DownloadPlatform.BAIDU) },
            onDismiss = { showBaiduSheet = false }
        )
    }

    // 已登录 139：点击卡片弹出账号信息底部弹窗（含多账号管理）
    val c139Accounts by multiAccountViewModel.accountsOf(DownloadPlatform.C139).collectAsState()
    if (showC139Sheet && c139Account != null) {
        C139AccountSheet(
            account = c139Account,
            accounts = c139Accounts,
            onSetPrimary = { multiAccountViewModel.setPrimary(DownloadPlatform.C139, it) },
            onRename = { id, remark -> multiAccountViewModel.rename(DownloadPlatform.C139, id, remark) },
            onRemove = { multiAccountViewModel.remove(DownloadPlatform.C139, it) },
            onAddAccount = { onAddAccount(DownloadPlatform.C139) },
            onDismiss = { showC139Sheet = false }
        )
    }

    // 已登录 123：点击卡片弹出账号信息底部弹窗（含多账号管理）
    val pan123Accounts by multiAccountViewModel.accountsOf(DownloadPlatform.PAN123).collectAsState()
    if (showPan123Sheet && pan123Account != null) {
        Pan123AccountSheet(
            account = pan123Account,
            accounts = pan123Accounts,
            onSetPrimary = { multiAccountViewModel.setPrimary(DownloadPlatform.PAN123, it) },
            onRename = { id, remark -> multiAccountViewModel.rename(DownloadPlatform.PAN123, id, remark) },
            onRemove = { multiAccountViewModel.remove(DownloadPlatform.PAN123, it) },
            onAddAccount = { onAddAccount(DownloadPlatform.PAN123) },
            onDismiss = { showPan123Sheet = false }
        )
    }

    // 已登录 115：点击卡片弹出账号信息底部弹窗（含多账号管理）
    val pan115Accounts by multiAccountViewModel.accountsOf(DownloadPlatform.PAN115).collectAsState()
    if (showPan115Sheet && pan115Account != null) {
        Pan115AccountSheet(
            account = pan115Account,
            accounts = pan115Accounts,
            onSetPrimary = { multiAccountViewModel.setPrimary(DownloadPlatform.PAN115, it) },
            onRename = { id, remark -> multiAccountViewModel.rename(DownloadPlatform.PAN115, id, remark) },
            onRemove = { multiAccountViewModel.remove(DownloadPlatform.PAN115, it) },
            onAddAccount = { onAddAccount(DownloadPlatform.PAN115) },
            onDismiss = { showPan115Sheet = false }
        )
    }

    // 已登录光鸭：点击卡片弹出账号信息底部弹窗（含多账号管理）
    val guangyaAccounts by multiAccountViewModel.accountsOf(DownloadPlatform.GUANGYA).collectAsState()
    if (showGuangYaSheet && guangyaAccount != null) {
        GuangYaAccountSheet(
            account = guangyaAccount,
            accounts = guangyaAccounts,
            onSetPrimary = { multiAccountViewModel.setPrimary(DownloadPlatform.GUANGYA, it) },
            onRename = { id, remark -> multiAccountViewModel.rename(DownloadPlatform.GUANGYA, id, remark) },
            onRemove = { multiAccountViewModel.remove(DownloadPlatform.GUANGYA, it) },
            onAddAccount = { onAddAccount(DownloadPlatform.GUANGYA) },
            onDismiss = { showGuangYaSheet = false }
        )
    }

    // 已登录蓝奏优享：点击卡片弹出账号信息底部弹窗（含多账号管理）
    val ilanzouAccounts by multiAccountViewModel.accountsOf(DownloadPlatform.ILANZOU).collectAsState()
    if (showILanzouSheet && ilanzouAccount != null) {
        ILanzouAccountSheet(
            account = ilanzouAccount,
            accounts = ilanzouAccounts,
            onSetPrimary = { multiAccountViewModel.setPrimary(DownloadPlatform.ILANZOU, it) },
            onRename = { id, remark -> multiAccountViewModel.rename(DownloadPlatform.ILANZOU, id, remark) },
            onRemove = { multiAccountViewModel.remove(DownloadPlatform.ILANZOU, it) },
            onAddAccount = { onAddAccount(DownloadPlatform.ILANZOU) },
            onDismiss = { showILanzouSheet = false }
        )
    }

    // 已登录蓝奏云：点击卡片弹出账号信息底部弹窗（含多账号管理）
    val lanzouAccounts by multiAccountViewModel.accountsOf(DownloadPlatform.LANZOU).collectAsState()
    if (showLanzouSheet && lanzouAccount != null) {
        LanzouAccountSheet(
            account = lanzouAccount,
            accounts = lanzouAccounts,
            onSetPrimary = { multiAccountViewModel.setPrimary(DownloadPlatform.LANZOU, it) },
            onRename = { id, remark -> multiAccountViewModel.rename(DownloadPlatform.LANZOU, id, remark) },
            onRemove = { multiAccountViewModel.remove(DownloadPlatform.LANZOU, it) },
            onAddAccount = { onAddAccount(DownloadPlatform.LANZOU) },
            onDismiss = { showLanzouSheet = false }
        )
    }

    // 视频平台账号弹窗：需要登录且已登录的平台点「管理」打开
    showVideoSheet?.let { platform ->
        VideoAccountSheet(
            platform = platform,
            accounts = videoAccounts.filter { it.platform == platform.name },
            onSetPrimary = { onVideoSetPrimary(platform, it) },
            onRename = onVideoRename,
            onRemove = onVideoRemove,
            onRemoveAll = { onVideoRemoveAll(platform) },
            onAddAccount = { onVideoAddAccount(platform) },
            onDismiss = { showVideoSheet = null }
        )
    }

    // GitHub 卡片「更多」菜单：浏览我的主页 / 配置 Token / 清除 Token（清除由上层做二次确认）
    if (showGitHubSheet) {
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showGitHubSheet = false },
            sheetState = sheetState
        ) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = "GitHub",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
                // 浏览我的主页
                TextButton(
                    onClick = {
                        showGitHubSheet = false
                        onGitHubBrowseHome()
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) { Text("浏览我的主页", modifier = Modifier.fillMaxWidth()) }
                // 配置 Token
                TextButton(
                    onClick = {
                        showGitHubSheet = false
                        onGitHubTokenClick()
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) { Text("配置 Token", modifier = Modifier.fillMaxWidth()) }
                // 清除 Token
                TextButton(
                    onClick = {
                        showGitHubSheet = false
                        onGitHubClearToken()
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Text(
                        "清除 Token",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun DriveAccountCard(
    account: DriveAccount,
    /** 网盘空间详情（已登录且有数据时在卡片内显示进度条）；null 不显示 */
    quota: QuotaInfo? = null,
    onClick: (() -> Unit)? = null,
    /** 已登录时右侧「三个点」更多按钮（打开账号弹窗）；null 则不显示 */
    onMoreClick: (() -> Unit)? = null,
    /** true = 不画自己的卡片外壳，作为外层分组卡里的一行（页面里所有网盘行都用这个） */
    bare: Boolean = false
) {
    // 账号行统一：14dp 圆角、淡灰底、无描边无阴影（MoePal 的网盘列表就是这种"扁平灰卡"），
    // 行高约 68dp；9 行连排下来是一份干净的清单，而不是 9 块高光白卡。
    val cardShape = RoundedCornerShape(TshinRadius.card)
    val content: @Composable () -> Unit = {
        DriveAccountCardContent(
            account = account,
            quota = quota,
            clickable = onClick != null,
            onMoreClick = onMoreClick
        )
    }

    if (bare) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        ) { content() }
        return
    }
    Card(
        onClick = onClick ?: {},
        enabled = onClick != null,
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) { content() }
}

@Composable
private fun DriveAccountCardContent(
    account: DriveAccount,
    quota: QuotaInfo? = null,
    clickable: Boolean,
    onMoreClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 品牌图标统一放进 42dp 的浅底方块里。
        // 这些 Logo 有的自带渐变圆角底、有的是透明底图形，直接并排会大小不一、边缘参差；
        // 统一给一个中性底之后，整列的视觉节奏才一致（未登录整体压暗表达状态）。
        val logoRes = drivePlatformLogoRes(account.id)
        if (logoRes != null) {
            // 品牌图标按自身形状原样画（MoePal 也是直接铺 logo，不额外套底框）：
            // 这些 png 本身带圆角/色彩，再垫一层灰底反而显脏。未登录整体压暗表达状态。
            Image(
                painter = painterResource(logoRes),
                contentDescription = null,
                modifier = Modifier
                    .size(44.dp)
                    .alpha(if (account.isLoggedIn) 1f else 0.45f),
                contentScale = ContentScale.Fit
            )
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = account.avatarText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (account.isLoggedIn) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)
                    }
                )
                if (account.isLoggedIn) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = account.description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // 已登录且有空间数据：卡片内展示已用空间（出现时淡入 + 纵向展开，避免突兀）
            AnimatedVisibility(
                visible = account.isLoggedIn && quota != null,
                enter = fadeIn(effectsDefault()) + expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec = spatialDefault()
                ),
                exit = fadeOut(effectsFast()) + shrinkVertically(animationSpec = spatialFast())
            ) {
                Column {
                    Spacer(modifier = Modifier.height(7.dp))
                    quota?.let { QuotaInlineBar(it) }
                }
            }
        }

        when {
            account.isLoggedIn && onMoreClick != null -> IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = "更多",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // 未登录不再重复写 9 次「去登录」——整行可点，右侧一个箭头即可表达"进去登录"
            else -> TshinChevron()
        }
    }
}

/** 网盘卡片内空间进度条：已用 / 总容量 + 细进度条 */
@Composable
private fun QuotaInlineBar(quota: QuotaInfo) {
    val ratio = if (quota.total > 0) {
        (quota.used.toFloat() / quota.total.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Column {
        Text(
            text = "已用 ${formatBytes(quota.used)} / ${formatBytes(quota.total)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        YunXWavyProgress(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            // 容量占比是静态数据，不滚动波浪（滚动的波浪会让人误以为有任务在进行）
            waving = false
        )
    }
}

@Composable
private fun LoginBadge(isLoggedIn: Boolean) {
    val (label, color) = if (isLoggedIn) {
        "已登录" to MaterialTheme.colorScheme.primary
    } else {
        "未登录" to MaterialTheme.colorScheme.outline
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color = color, shape = CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 字节数格式化：B / KB / MB / GB / TB */
private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.size - 1) {
        value /= 1024
        unit++
    }
    return if (unit == 0) "${bytes} B"
    else String.format("%.1f %s", value, units[unit])
}