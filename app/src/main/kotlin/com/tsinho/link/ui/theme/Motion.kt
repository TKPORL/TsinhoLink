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

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * 全项目动效规格（Material 3 Expressive 弹簧）：位移/尺寸用 spatial，透明度/颜色用 effects。
 *
 * **为什么不直接写 `MaterialTheme.motionScheme`**：它是 `@Composable` 属性，只能出现在 composable 作用域里；
 * 而 `AnimatedContent` 的 `transitionSpec`、`remember {}` 内的动画等位置是**普通 lambda**，
 * 在那里读它会直接编译失败（`@Composable invocations can only happen from the context of a @Composable function`）。
 * `MotionScheme` 本身是普通对象、取规格的方法也不是 composable，因此这里做成顶层函数：
 * composable 与普通 lambda 都能调用，省掉每处都要「先 hoist 成局部变量」的样板。
 *
 * **单一来源**：[AppMotionScheme] 同时被主题（`Theme.kt` 的 `MaterialExpressiveTheme`）与本文件使用，
 * 所以组件内部动效与页面自定义动效永远同源；改一处即可全局切换风格（expressive ↔ standard）。
 *
 * **选型约定**：`spatial*` = 位置/尺寸/缩放/旋转；`effects*` = 透明度/颜色。
 * `*Default` = 进入与常规变化；`*Fast` = 退出与小范围变化。
 */

/** 移位/尺寸/缩放/旋转的默认规格（进入） */
fun <T> spatialDefault(): FiniteAnimationSpec<T> = AppMotionScheme.defaultSpatialSpec()

/** 移位/尺寸/缩放/旋转的快速规格（退出、小范围变化） */
fun <T> spatialFast(): FiniteAnimationSpec<T> = AppMotionScheme.fastSpatialSpec()

/** 透明度/颜色的默认规格（进入） */
fun <T> effectsDefault(): FiniteAnimationSpec<T> = AppMotionScheme.defaultEffectsSpec()

/** 透明度/颜色的快速规格（退出、小范围变化） */
fun <T> effectsFast(): FiniteAnimationSpec<T> = AppMotionScheme.fastEffectsSpec()

/**
 * 按压回弹：按下轻微收缩（默认 4%），松手用弹簧回弹（略过头再归位）。
 *
 * 规格依据 `tsinho-motion-library` 的「按压回弹」条目：
 * - 压缩比例 3%–5%（这里 4%，不缩到 0，避免夸张）；
 * - 按下**立即**响应（90ms 到位，不能等松手才动）；
 * - 松手走弹簧并允许轻微 overshoot；「动效收尾原则」要求 200–400ms 内收住且不改最终状态；
 * - 只挂在可点元素上，滚动列表的拖动手势不要复用（避免滚动时误触发）。
 *
 * 用法：`Modifier.pressScale(interactionSource)`，并把同一个 interactionSource 交给组件的
 * `interactionSource` 参数（Material3 的 Button / IconButton 都支持），否则拿不到按下状态。
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        // 按下用短 tween（手感"立刻有反应"）；松手用低阻尼弹簧：略过头再回到 1.0，
        // 视觉上就是"压过头再弹回来"，比直接回位更有重量感
        animationSpec = if (pressed) {
            tween(durationMillis = 90)
        } else {
            spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
