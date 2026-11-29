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

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tsinho.link.data.publicparse.PublicParseApi
import com.tsinho.link.ui.viewmodel.PublicParseViewModel
import java.util.Locale

/**
 * 公益通道的「分享内容」页。
 *
 * ★ **刻意不自带 Scaffold / TopAppBar**：官方链路的 `ShareDetailScreen` 也是这样 ——
 *   顶栏由外层（MainScreen 的可折叠顶栏）负责，页面里只有列表 + 顶部面包屑。
 *   自带顶栏会变成"两个标题"、滚动手势也接不上，跟官方页一眼看出不同（用户报过）。
 */
@Composable
fun PublicParseDetailScreen(
    viewModel: PublicParseViewModel,
    onBack: () -> Unit,
    /** 下载入队成功后切到下载页（用户要求：不要停在文件页只提示一句） */
    onOpenDownloads: () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    modifier: Modifier = Modifier,
) {
    val list = viewModel.fileList ?: return
    BackHandler { onBack() }
    // 点文件先弹操作框（对齐官方分享页的"下载/转存"交互；公益通道只需要「下载」）
    var pendingFile by remember { mutableStateOf<PublicParseApi.FileEntry?>(null) }

    LaunchedEffect(viewModel.requestOpenDownloads) {
        if (viewModel.requestOpenDownloads) {
            viewModel.consumeOpenDownloads()
            onOpenDownloads()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (scrollBehavior != null) {
                    Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                } else Modifier
            ),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 顶部面包屑：返回箭头 + 「分享内容 / 当前目录」（官方页同款结构）
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 根目录时箭头 = 回输入页；子目录时 = 回上级
                val atRoot = viewModel.currentDir == "/"
                IconButton(onClick = { if (atRoot) onBack() else viewModel.goUpDir() }) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (atRoot) "返回" else "返回上级"
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (atRoot) "分享内容" else viewModel.currentDir,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                    Text(
                        text = "共 ${list.files.size} 项",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 来源说明（公益通道不是官方链路，一句交代清楚即可，不抢视觉）
        item {
            Text(
                text = "由${viewModel.channel.name}提供 · 无需登录网盘",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 进目录/刷新时的加载动画（官方页也有这一步，否则列表会"突然出现"）
        if (viewModel.isBusy) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("加载中…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        items(list.files) { f ->
            PublicFileRow(
                file = f,
                busy = viewModel.downloadingFsId == f.fsId,
                onOpen = { viewModel.openFolder(f) },
                onDownload = { pendingFile = f }
            )
        }

        viewModel.error?.let { msg ->
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        msg,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    pendingFile?.let { f ->
        AlertDialog(
            onDismissRequest = { pendingFile = null },
            icon = { Icon(Icons.Filled.InsertDriveFile, contentDescription = null) },
            title = { Text(f.name, style = MaterialTheme.typography.titleSmall) },
            text = {
                Text(
                    humanSizeText(f.size) + " · 由" + viewModel.channel.name + "提供",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingFile = null
                    viewModel.download(f)
                }) { Text("下载") }
            },
            dismissButton = {
                TextButton(onClick = { pendingFile = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun PublicFileRow(
    file: PublicParseApi.FileEntry,
    busy: Boolean,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            // 文件夹进目录、文件直接取直链下载（官方分享页也是整行可点）
            .clickable { if (file.isDir) onOpen() else onDownload() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 圆形底色图标（与官方分享列表一致）
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (file.isDir) Icons.Filled.Folder else Icons.Filled.InsertDriveFile,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    file.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2
                )
                Text(
                    if (file.isDir) "文件夹" else humanSizeText(file.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // 右侧统一箭头；下载中显示转圈
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun humanSizeText(bytes: Long): String {
    if (bytes <= 0) return "未知大小"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var v = bytes.toDouble()
    var i = 0
    while (v >= 1024 && i < units.lastIndex) {
        v /= 1024
        i++
    }
    return String.format(Locale.US, if (i == 0) "%.0f %s" else "%.1f %s", v, units[i])
}
