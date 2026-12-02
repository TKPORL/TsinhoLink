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

package com.tsinho.link.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 全应用统一的设计令牌（"干净白底 + 软卡片"）。
 *
 * ★ 参照物是 MoePal：**纯白底 + 白卡 + 1px #E5E5E5 描边、零投影**、墨黑粗标题（16sp）、
 *   灰色次要字（12–13sp）、单一靛蓝强调色、灰胶囊 chip、#F3F3F3 细分隔线、12dp 圆角。
 *   数据来自截图像素实测（见 docs/UI重绘-实测规范.md），不是目测。
 * ★ 为什么集中在这里：此前各页面自己写 16/20/22/24dp 边距与各自圆角，同一份 App 里节奏全不一样。
 *   新增页面一律从这里取，不要再出现"这个卡 22dp、那个卡 16dp"。
 */
object TshinSpace {
    /** 左右安全边距：所有 Tab 页统一 20dp */
    val gutter = 20.dp
    /** 卡片内边距 */
    val card = 16.dp
    /** 图标与文字之间 */
    val s = 10.dp
    /** 行与行之间 */
    val m = 14.dp
    /** 卡片与卡片之间 */
    val l = 14.dp
    /** 区块之间 */
    val xl = 22.dp
}

object TshinRadius {
    /** 卡片外框 */
    val card = 16.dp
    /** 卡内小块（输入框、图标底、地址块） */
    val tile = 10.dp
    /** 按钮：12dp 圆角矩形（去 AI 味版定稿；渐变/胶囊按钮已废弃） */
    val button = 12.dp
    /** 胶囊（标签、徽章用） */
    val pill = 100.dp
}

/**
 * 卡片投影：**已停用**（保留签名供旧调用点编译）。
 * MoePal 是纯平界面：白底 + 白卡 + 1px #E5E5E5 描边，没有任何投影 ——
 * 之前那层淡阴影正是"说不上来的怪"的主要来源之一（投影 + 描边 + 色块三套层次叠在一起）。
 */
@Composable
fun Modifier.tshinCardShadow(shape: Shape = RoundedCornerShape(TshinRadius.card)): Modifier = this

/**
 * 页面背景：启动页同款柔渐变，但只保留顶部淡薄一层（#F4EEF3 → 34% 处汇入 #F5F4F9），
 * 往下整页是安静的灰紫底 —— 氛围在、不喧宾（去 AI 味版定稿）。
 * 深色模式：压暗的深紫黑，保持同一种"氛围"。
 */
@Composable
fun TshinPageGradient(): Brush = Brush.verticalGradient(
    colorStops = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        arrayOf(
            0f to Color(0xFFF4EEF3),
            0.34f to Color(0xFFF5F4F9),
            1f to Color(0xFFF5F4F9)
        )
    } else {
        arrayOf(
            0f to Color(0xFF17141F),
            0.34f to Color(0xFF111019),
            1f to Color(0xFF0D0C13)
        )
    }
)

/**
 * 统一卡片：纯白 + 16dp 圆角 + **零投影零描边**（去 AI 味版定稿）。
 * 分层全靠底色（灰紫）与卡片（纯白）的对比，装饰一律不加。
 */
@Composable
fun TshinCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(TshinRadius.card),
    color: Color = MaterialTheme.colorScheme.surface,
    contentPadding: Dp = TshinSpace.card,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = color
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * 区块标题：就是一行灰色小字（MoePal 的「下载设置 / 外观」那种），右侧可选操作。
 * 不要加竖线、不要加粗 —— 分组靠留白和卡片本身表达，标题一抢眼整页就"噪"。
 */
@Composable
fun TshinSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/**
 * 圆角图标块：40dp / 淡灰底 / 深色图标。
 * 只用在"最近解析""收藏"这类清单行上；设置项里**不放**前置图标（MoePal 本身也没有）。
 */
@Composable
fun TshinIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 19.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
    container: Color = MaterialTheme.colorScheme.surfaceContainerHigh
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(TshinRadius.tile),
        color = container
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(iconSize),
                tint = tint
            )
        }
    }
}

/**
 * 分组内分段圆角：一组首尾相接的行看起来是"一整张卡"。
 * 首行圆上两角、末行圆下两角、中间只留 2dp 内圆角（配合 RowDivider 就是 iOS 分组表）。
 */
@Composable
fun tshinGroupShape(index: Int, count: Int): Shape {
    val outer = TshinRadius.card
    val inner = 2.dp
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

/** 尾部箭头：10dp 宽的细箭头，颜色用 outlineVariant 再深一档 */
@Composable
fun TshinChevron(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        modifier = modifier.size(20.dp),
        tint = MaterialTheme.colorScheme.outline
    )
}

/** 分组内分隔线：从左侧 16dp 开始（iOS inset group 惯例），颜色极淡 */
@Composable
fun TshinRowDivider(startInset: Dp = 16.dp) {
    HorizontalDivider(
        modifier = Modifier.padding(start = startInset),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

/** 主按钮：品牌色实心，50dp 高、16dp 圆角；禁用态走中性灰（MoePal 的「开始解析」就是这形态） */
@Composable
fun TshinPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingText: String = "处理中…"
) {
    // 按压回弹：按下收缩 4%、松手弹簧回位（规格见 Motion.kt 的 pressScale 注释）
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .pressScale(interaction),
        enabled = enabled && !loading,
        interactionSource = interaction,
        shape = RoundedCornerShape(TshinRadius.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = loadingText, style = MaterialTheme.typography.labelLarge)
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** 灰色胶囊标签（支持类型、状态等）：淡灰底 + 次级文字色 */
@Composable
fun TshinPill(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
    contentColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(TshinRadius.pill),
        color = container
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor
        )
    }
}

/** 强调胶囊：品牌色淡底 + 品牌色文字（MoePal 的「历史」那颗） */
@Composable
fun TshinAccentPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(TshinRadius.pill),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** 空态卡：白卡 + 灰图标 + 一句说明 */
@Composable
fun TshinEmptyHint(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    TshinCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TshinIconTile(
                icon = icon,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
