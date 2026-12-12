package com.akira.island.service

import android.content.Context
import android.media.AudioManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.akira.island.R
import com.akira.island.core.AlarmInfo
import com.akira.island.core.Notice
import com.akira.island.core.NoticeStyle
import com.akira.island.core.Tints
import com.akira.island.island.Ios

internal const val LOW_BATTERY_THRESHOLD = 5

/** Shared presentation for received system events and their local examples. */
internal class SystemEventNotices(private val context: Context) {
    private fun icon(id: Int) = Ios.load(context, id)
    private fun onOff(on: Boolean) = if (on) "开启" else "关闭"
    private fun connected(on: Boolean) = if (on) "已连接" else "已断开"

    fun wifi(on: Boolean) = Notice(
        "Wi-Fi", if (on) "已连接" else "已断开",
        icon(R.drawable.ios_wifi), if (on) Tints.Blue else Tints.Gray,
    )

    fun usb(on: Boolean, name: String? = null) = Notice(
        name ?: "USB 设备", connected(on),
        icon(R.drawable.ios_hardware_chip), if (on) Tints.Teal else Tints.Gray,
    )

    fun headset(on: Boolean, name: String? = null, level: Int? = null) = Notice(
        name ?: "耳机",
        icon = icon(R.drawable.ios_headset),
        tint = if (on) Tints.Green else Tints.Gray,
        ring = HeadsetBatteryTracker.ring(level).takeIf { on },
        caption = connected(on),
    )

    fun unplugged(level: Int) = Notice(
        "已断开电源", if (level >= 0) "$level%" else null,
        icon(R.drawable.ios_battery_full), Tints.Orange, battery = level.takeIf { it >= 0 },
    )

    fun lowBattery(level: Int) = Notice(
        "电量低", "$level%", icon(R.drawable.ios_battery_dead), Tints.Red, battery = level,
    )

    fun airplane(on: Boolean) = Notice(
        "飞行模式", onOff(on), icon(R.drawable.ios_airplane), if (on) Tints.Orange else Tints.Gray,
    )

    fun doNotDisturb(on: Boolean) = Notice(
        "勿扰模式", onOff(on), icon(R.drawable.ios_moon), if (on) Tints.Purple else Tints.Gray,
    )

    fun brightness(auto: Boolean) = Notice(
        "亮度", if (auto) "自动" else "手动",
        icon(if (auto) R.drawable.ios_sunny else R.drawable.ios_contrast), Tints.Yellow,
    )

    fun ringer(mode: Int): Notice? = when (mode) {
        AudioManager.RINGER_MODE_NORMAL -> Notice("", "响铃", icon(R.drawable.ios_notifications),
            Color.White, style = NoticeStyle.PILL)
        AudioManager.RINGER_MODE_VIBRATE -> Notice("", "振动", icon(R.drawable.ios_phone_portrait),
            Tints.Purple, style = NoticeStyle.PILL)
        AudioManager.RINGER_MODE_SILENT -> Notice("", "静音", icon(R.drawable.ios_notifications_off),
            Tints.Red, style = NoticeStyle.PILL)
        else -> null
    }

    fun unlocked() = Notice("", null, icon(R.drawable.ios_lock_open), Color.White, style = NoticeStyle.PILL)

    fun alarm(next: AlarmInfo) = Notice(
        title = "闹钟",
        icon = icon(R.drawable.ios_alarm),
        tint = Tints.Orange,
        style = NoticeStyle.ALARM,
        alarm = next,
        extraMs = 2_000,
    )

    fun paid(amount: String, caption: String? = null, appIcon: ImageBitmap? = null) = Notice(
        title = "支付成功",
        state = amount.ifBlank { null },
        icon = icon(R.drawable.ios_checkmark_circle),
        tint = Tints.Green,
        caption = caption,
        style = NoticeStyle.PAY_DONE,
        appIcon = appIcon,
        extraMs = 900,
    )
}
