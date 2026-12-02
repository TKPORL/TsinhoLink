package com.tsinho.link.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.tsinho.link.ui.theme.effectsDefault
import com.tsinho.link.ui.theme.effectsFast
import com.tsinho.link.ui.theme.spatialDefault

/**
 * 全屏页进场动画。
 *
 * 背景：主界面里那些「登录页 / 独立全屏页」是用 `if (showXxx) { XxxScreen(); return }` 这种**提前返回**
 * 的方式切换的 —— 它们既不在 Tab 的 AnimatedContent 里，也不在 overlay 的 AnimatedVisibility 里，
 * 于是点进去就是硬切，观感像页面闪了一下。
 *
 * 用法：把页面调用整体包进来即可：
 * ```
 * if (showQuarkLogin) {
 *     FullScreenEnter { QuarkLoginScreen(...) }
 *     return
 * }
 * ```
 *
 * ★ 用 [MutableTransitionState] 把 `targetState` 在**首帧之前**就置为 true：
 * 直接用 `AnimatedVisibility(visible = remember { true })` 会因为初始值即 true 而**不播放**动画；
 * 若先 false 再 `LaunchedEffect` 改 true，又会先空一帧闪白。两者都不合适。
 *
 * ★ 位移/透明度规格取全项目统一的 [spatialDefault] / [effectsDefault]（见 Motion.kt），
 * 与 Tab 切换、overlay 进出保持同一手感；退出只做快速淡出（页面被移除时宿主不等待动画，故不做位移）。
 */
@Composable
fun FullScreenEnter(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val state = remember {
        MutableTransitionState(false).apply { targetState = true }
    }
    AnimatedVisibility(
        visibleState = state,
        enter = fadeIn(animationSpec = effectsDefault()) +
            slideInHorizontally(animationSpec = spatialDefault()) { it / 14 },
        exit = fadeOut(animationSpec = effectsFast()),
        modifier = modifier.fillMaxSize()
    ) {
        content()
    }
}
