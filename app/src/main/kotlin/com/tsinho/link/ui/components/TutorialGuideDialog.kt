package com.tsinho.link.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * 教程分享地址（两个网盘同一份教程）。
 * ★ 换教程只改这两行；要免发版可改为 announcement.json 远程下发。
 * - 百度网盘：教程本体（带提取码 pwd，压缩包解压密码 1）
 * - 移动云盘：同一份教程的备份，**移动云盘下载不限速**，用户嫌百度慢时走这条
 */
internal const val TUTORIAL_URL_BAIDU =
    "https://pan.baidu.com/s/1OyxyEx7iR5nAAsK9FrYSIw?pwd=839m"
internal const val TUTORIAL_URL_139 =
    "https://yun.139.com/shareweb/#/w/i/2yA8FBmc7pT0e"

/**
 * 「建议先看这个教程」引导弹窗（首页点开始解析 / 首页教程卡片 / 百度账号页点登录 三处共用）。
 *
 * 为什么要有这个弹窗：工具内直连百度分享会被判第三方调用，轻则限速重则封号
 * （用户本人被封过一次）。所以这里不提供"继续在原链路里登录"的出口，只给两个教程入口。
 */
@Composable
fun TutorialGuideDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current

    fun open(url: String) {
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
        runCatching { context.startActivity(intent) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
        title = { Text("建议先看这个教程") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "百度网盘想要不限速，可以看一下新教程。使用这类解析工具会导致百度账号被封，" +
                        "因此本人决定暂停对百度解析支持，并提供新的百度不限速下载教程，" +
                        "点击下方按钮即可下载查看。",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "注：解压密码为\u201C1\u201D",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { open(TUTORIAL_URL_BAIDU) },
                        modifier = Modifier.weight(1f)
                    ) { Text("百度网盘") }
                    Button(
                        onClick = { open(TUTORIAL_URL_139) },
                        modifier = Modifier.weight(1f)
                    ) { Text("移动云盘") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
