package com.akira.island.data

import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.roundToInt

@Serializable
enum class MessagePosition(val title: String) {
    CAPSULE("对齐胶囊"), STATUS_BAR("状态栏下方"), CUSTOM("自定义"),
}

internal const val MAX_MESSAGE_TOP_TENTHS = 1200

internal val IslandSettings.customMessageTopDp: Float
    get() = (messageTopTenths ?: (topOffsetDp * 10).roundToInt()).coerceIn(0, MAX_MESSAGE_TOP_TENTHS) / 10f

/** 竖屏时以屏幕顶部为原点。对齐时保留胶囊微调的半格精度。 */
internal fun IslandSettings.messageTopDp(statusBarDp: Float): Float = when (messagePosition) {
    MessagePosition.CAPSULE -> topOffsetDp
    MessagePosition.STATUS_BAR -> maxOf(topOffsetDp, statusBarDp + 4f)
    MessagePosition.CUSTOM -> customMessageTopDp
}

internal fun IslandSettings.withMessageTop(tenths: Int) = copy(
    messagePosition = MessagePosition.CUSTOM,
    messageTopTenths = tenths.coerceIn(0, MAX_MESSAGE_TOP_TENTHS),
)

/** 向下移动时仍要完整容纳消息历史和回复框，不能压缩可用高度。 */
internal val IslandSettings.panelDropRoomDp: Int
    get() {
        val cards = if (expandBelowStatusBar || messagePosition == MessagePosition.STATUS_BAR) 96 else 0
        val message = if (messagePosition == MessagePosition.CUSTOM)
            ceil(customMessageTopDp - topOffsetDp).toInt() else 0
        return maxOf(cards, message)
    }
