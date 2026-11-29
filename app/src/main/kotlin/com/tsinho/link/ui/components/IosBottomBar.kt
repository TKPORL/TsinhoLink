/*
 * TsinhoLink - 网盘 / 视频分享链接解析与高速下载工具
 *
 * 底部导航（悬浮透明版）：无底、无描边、无投影，四个条目直接浮在页面渐变上；
 * 选中项背后一枚品牌色淡底胶囊指示器，切 Tab 时从旧位置平滑滑到新位置（弹簧动效）。
 */

package com.tsinho.link.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tsinho.link.ui.navigation.MainTab

/** 条目区高度（不含悬浮外边距与系统导航条内边距） */
private val BarHeight = 60.dp

/** 选中指示胶囊高度：只比条目区矮 4dp（用户反馈胶囊"两边长上下短"，要上下拉满） */
private val PillHeight = 56.dp

/** 指示胶囊相对条目格左右各留的呼吸位 */
private val PillInset = 8.dp

/**
 * 悬浮透明底部导航（用户定稿：不要白底胶囊卡）。
 *
 * - 无背景/描边/投影：图标和文字直接浮在页面渐变上；
 * - 选中项 = 主色 12% 淡底圆角胶囊，切换 Tab 时从旧条目**滑**到新条目（animateDpAsState 弹簧）；
 * - 点击不再画水波纹（滑动的胶囊本身就是反馈），条目保持整格可点。
 * 系统手势条区域（navigationBarsPadding）完全留空。
 */
@Composable
fun IosBottomBar(
    currentTab: MainTab,
    onTabSelected: (MainTab) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 10.dp)
    ) {
        val tabs = MainTab.entries
        val itemWidth = maxWidth / tabs.size
        val pillWidth = itemWidth - PillInset * 2
        val selectedIndex = tabs.indexOf(currentTab)

        // 指示胶囊的左缘：选中项变化时弹簧滑过去（这就是「从解析滑到账号」的动效）
        val pillLeft by animateDpAsState(
            targetValue = itemWidth * selectedIndex + PillInset,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "tabPillLeft"
        )

        // 选中指示胶囊（画在条目下层）
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = pillLeft)
                .padding(top = (BarHeight - PillHeight) / 2)
                .size(width = pillWidth, height = PillHeight)
                .clip(RoundedCornerShape(23.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
        )

        // 四个条目：透明可点，无水波纹（滑动胶囊就是反馈）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = tab == currentTab
                val tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                val interaction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(BarHeight)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onTabSelected(tab) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.title,
                        modifier = Modifier.size(22.dp),
                        tint = tint
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.title,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = tint
                    )
                }
            }
        }
    }
}
