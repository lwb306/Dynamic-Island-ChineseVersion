package com.akira.island.island

/** Filter after app/foreground checks, before selecting either the main capsule or its bubble. */
internal fun List<Act>.visibleActivities(expandedOnly: Boolean, expanded: Boolean): List<Act> =
    if (expandedOnly && !expanded) filterNot { it is Act.MediaA } else this

internal fun musicGestureTarget(current: Act, hasHiddenPlayer: Boolean, swipeDown: Boolean): String? {
    if (!hasHiddenPlayer) return null
    if (current == Act.Idle) return "media"
    if (!swipeDown || current.transient || current is Act.CallA ||
        current is Act.TimerA && current.t.ringing) return null
    return "media"
}
