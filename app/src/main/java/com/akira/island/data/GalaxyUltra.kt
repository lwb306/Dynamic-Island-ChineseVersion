package com.akira.island.data

import android.os.Build

internal object GalaxyUltra {
    fun matches(manufacturer: String, model: String): Boolean =
        manufacturer.equals("samsung", ignoreCase = true) &&
            model.startsWith("SM-S948", ignoreCase = true)

    val current by lazy { matches(Build.MANUFACTURER.orEmpty(), Build.MODEL.orEmpty()) }

    // Center at 21 dp on the SM-S9480. Keep the user's width, colors and activity sizes.
    fun align(settings: IslandSettings): IslandSettings {
        val height = settings.fineHeight ?: settings.height * 10
        val top = (210 - height / 2).coerceAtLeast(0)
        return settings.copy(notch = false, offsetX = 0, fineOffsetX = null, offsetY = top / 10,
            fineOffsetY = top, sizeCenterRemainder = 0, cameraGap = maxOf(settings.cameraGap, 30))
    }

    // At 600 dpi the full 1440x2250 drawing buffer is unnecessarily large for a pill.
    // Leave headroom for glow, the auxiliary bubble, and the 124 dp face animation.
    fun bandDp(full: Int, compact: Boolean, height: Float, extra: Int): Int =
        if (compact && height + extra <= 120f) minOf(full, 208) else full
}
