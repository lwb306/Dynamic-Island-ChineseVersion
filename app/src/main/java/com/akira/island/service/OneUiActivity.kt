package com.akira.island.service

import android.os.Bundle

/** One UI 8.5 ongoing notification fields. Do not inflate third-party RemoteViews here. */
internal object OneUiActivity {
    private const val PREFIX = "android.ongoingActivityNoti."
    private val labels = listOf("chipExpandedText", "nowbarPrimaryInfo", "nowbarSecondaryInfo",
        "primaryInfo", "secondaryInfo", "tertiaryInfo")

    fun texts(read: (String) -> CharSequence?): List<String> = labels.mapNotNull { field ->
        runCatching { read(PREFIX + field)?.takeIf { it.length in 1..256 }?.toString()?.trim()
            ?.takeIf(String::isNotEmpty) }.getOrNull()
    }.distinct()

    fun fields(bundle: Bundle, active: Boolean): List<String> =
        if (active && GalaxyDevice.samsung) texts(bundle::getCharSequence) else emptyList()

    fun progress(bundle: Bundle): Pair<Int, Int>? = runCatching {
        progress(bundle.getInt(PREFIX + "progress", -1), bundle.getInt(PREFIX + "progressMax", -1))
    }.getOrNull()

    fun progress(value: Int, maximum: Int): Pair<Int, Int>? =
        if (value >= 0 && value < maximum) value to maximum else null
}
