package com.akira.island.island

import com.akira.island.core.Notice
import com.akira.island.core.NoticeStyle
import com.akira.island.data.SideSwipe
import kotlin.math.abs

internal enum class NoticeSwipe { NONE, HIDE_BANNER, CLEAR_NOTIFICATION }

internal fun isUpwardSwipe(dx: Float, dy: Float, threshold: Float) =
    dy < -threshold && abs(dy) > abs(dx)

/** Swiping up only hides the overlay. Only a deliberate horizontal swipe can cancel a notification. */
internal fun Notice.swipeAction(
    activeId: Long?, replying: Boolean, dx: Float, dy: Float, upThreshold: Float, sideThreshold: Float,
): NoticeSwipe = when {
    id != activeId -> NoticeSwipe.NONE
    isUpwardSwipe(dx, dy, upThreshold) -> NoticeSwipe.HIDE_BANNER
    style == NoticeStyle.MESSAGE && message != null && !replying &&
        abs(dx) > sideThreshold && abs(dx) > abs(dy) -> NoticeSwipe.CLEAR_NOTIFICATION
    else -> NoticeSwipe.NONE
}

/** Selection affects rendering only. Gestures must keep the original order across swipes. */
internal fun List<Act>.withSelectedCard(selected: String?): List<Act> {
    if (selected == null) return this
    val index = indexOfFirst { it.id == selected }
    if (index <= 0 || first().blocksSwitching()) return this
    return toMutableList().apply { add(0, removeAt(index)) }
}

private fun Act.blocksSwitching() = transient || this is Act.CallA && c.incoming ||
    this is Act.TimerA && t.ringing

/** The charging details already live on the tools page. Include that page exactly once. */
internal fun List<Act>.hotspotPages(): List<Act> {
    val hotspot = firstOrNull { it is Act.HotspotA }
    val device = Act.Galaxy in this
    if (hotspot == null && !device) return emptyList()
    return buildList {
        if (hotspot != null) add(hotspot)
        add(Act.Idle)
        if (device) add(Act.Galaxy)
        addAll(this@hotspotPages.filterIsInstance<Act.MediaA>())
        addAll(this@hotspotPages.filterNot { it.transient || it is Act.HotspotA || it is Act.MediaA ||
            it is Act.ChargingA || it == Act.Idle || it == Act.Galaxy })
    }.distinctBy { it.id }
}

internal data class CardDestination(val id: String, val expand: Boolean)

internal val Act.isTabPage: Boolean
    get() = this is Act.HotspotA || this == Act.Idle || this == Act.Galaxy

internal fun tabTravel(width: Int, direction: Int): Int = direction * (width + width / 40)

/** Screen-space travel of the page body. A swipe can wrap, or reach the same page in either direction. */
internal class TabMotion {
    private var target: String? = null
    private var travel = 0

    fun tap(pages: List<Act>, from: String, to: String, rtl: Boolean) {
        val start = pages.indexOfFirst { it.id == from }
        val end = pages.indexOfFirst { it.id == to }
        target = to
        // The new page enters from the side of its tab, so the content travels the opposite way.
        travel = when {
            start < 0 || end < 0 -> 0
            rtl -> end.compareTo(start)
            else -> start.compareTo(end)
        }
    }

    fun swipe(to: String, left: Boolean) {
        target = to
        travel = if (left) -1 else 1
    }

    fun direction(to: String): Int = if (target == to) travel else 0
}

internal fun cardSwipe(
    current: Act, activities: List<Act>, expanded: Boolean, mode: SideSwipe, forward: Boolean,
): CardDestination? {
    if (mode == SideSwipe.OFF || current.blocksSwitching()) return null
    val pages = when {
        expanded -> activities.hotspotPages()
        mode == SideSwipe.ACTIVITIES -> activities.filterNot { it.transient }.distinctBy { it.id }
        else -> emptyList()
    }
    if (pages.size < 2) {
        // A persistent hotspot replaces the idle capsule even when no other session is active.
        return if (!expanded && current is Act.HotspotA) CardDestination(Act.Idle.id, true) else null
    }
    val index = pages.indexOfFirst { it.id == current.id }
    if (index < 0) return null
    val target = pages[Math.floorMod(index + if (forward) 1 else -1, pages.size)]
    return CardDestination(target.id, expanded || target is Act.AlarmA)
}
