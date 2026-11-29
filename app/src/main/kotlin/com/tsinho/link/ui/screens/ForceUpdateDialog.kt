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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tsinho.link.ui.theme.TshinCard
import com.tsinho.link.ui.theme.TshinPrimaryButton

/**
 * 强制更新弹窗（远程开关：announcement.json 顶层 forceUpdate + minVersionCode + updateUrl）。
 *
 * ★ 三个"关不掉"：`onDismissRequest` 留空（返回键无效）、`dismissOnClickOutside = false`
 *   （点外部无效）、没有第二个按钮（唯一出口就是更新）。
 * 更新走浏览器下载（不申请安装权限，下载完用户自己点安装，最稳）。
 */
@Composable
fun ForceUpdateDialog(
    message: String?,
    updateUrl: String
) {
    val context = LocalContext.current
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
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            )
        }
    }
}
