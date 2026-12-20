package com.akira.island.ui

import android.os.Build
import android.os.PowerManager
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleStartEffect

internal const val PAGE_FRAME_RATE = 120f

/** Android 13 及以下只能填写屏幕实际支持的刷新率，保留 119.88 等原始值。 */
internal fun legacyPageRate(rates: List<Float>): Float =
    rates.filter { it > 60.5f && it <= PAGE_FRAME_RATE + 0.5f }.maxOrNull() ?: 0f

/** 同一窗口里的翻页和外层切换可能重叠，最后一段动画结束后再恢复。 */
internal class PageRateRequests(private val start: () -> (() -> Unit)?) {
    private var users = 0
    private var restore: (() -> Unit)? = null

    fun begin() {
        if (users++ == 0) restore = start()
    }

    fun end() {
        if (--users == 0) {
            val finish = restore
            restore = null
            finish?.invoke()
        }
    }
}

internal val LocalPageRate = staticCompositionLocalOf<PageRateRequests?> { null }

@Composable
internal fun rememberPageRate(): PageRateRequests {
    val view = LocalView.current
    return LocalPageRate.current ?: remember(view) { PageRateRequests { view.requestPageRate() } }
}

@Composable
internal fun PageRateEffect(moving: Boolean) {
    if (!moving) return
    val requests = LocalPageRate.current ?: return
    // 切到后台或无障碍窗口被隐藏时，Compose 可能在动画结束前停止出帧。
    LifecycleStartEffect(requests) {
        requests.begin()
        onStopOrDispose { requests.end() }
    }
}

private fun View.requestPageRate(): (() -> Unit)? {
    val root = rootView
    if (!root.isAttachedToWindow || !root.isShown || root.windowVisibility != View.VISIBLE) return null
    val power = context.getSystemService(PowerManager::class.java)
    if (power?.isPowerSaveMode == true || power?.isInteractive == false) return null
    val params = root.layoutParams as? WindowManager.LayoutParams ?: return null
    if (params.preferredDisplayModeId != 0) return null
    val rate = if (Build.VERSION.SDK_INT >= 34) PAGE_FRAME_RATE else {
        val screen = display ?: return null
        val current = screen.mode
        legacyPageRate(screen.supportedModes.filter {
            it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
        }.map { it.refreshRate })
    }
    if (rate <= 0f || params.preferredRefreshRate > rate) return null
    val manager = context.getSystemService(WindowManager::class.java) ?: return null
    val previous = params.preferredRefreshRate
    val viewRate = if (Build.VERSION.SDK_INT >= 35) requestedFrameRate else 0f
    // 仅操作当前绘制窗口，保留系统的自适应刷新、分辨率和其他窗口的设置。
    fun changeWindowRate(expected: Float, next: Float) {
        val current = root.layoutParams as? WindowManager.LayoutParams ?: return
        if (current.preferredRefreshRate != expected || expected == next) return
        current.preferredRefreshRate = next
        if (root.isAttachedToWindow) {
            runCatching { manager.updateViewLayout(root, current) }
                .onFailure { current.preferredRefreshRate = expected }
        }
    }
    changeWindowRate(previous, rate)
    if (Build.VERSION.SDK_INT >= 35) requestedFrameRate = rate
    return {
        if (Build.VERSION.SDK_INT >= 35 && requestedFrameRate == rate) requestedFrameRate = viewRate
        changeWindowRate(rate, previous)
    }
}
