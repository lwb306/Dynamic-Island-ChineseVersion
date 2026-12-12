package com.akira.island.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.annotation.RequiresApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Warning
import androidx.core.content.ContextCompat
import com.akira.island.core.IslandBus
import com.akira.island.core.Notice
import com.akira.island.core.Tints
import com.akira.island.core.tr
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.flow.MutableStateFlow

internal object GalaxyDevice {
    val samsung get() = Build.MANUFACTURER.equals("samsung", true)
    fun hasPen(context: Context) = samsung && context.packageManager.hasSystemFeature("com.sec.feature.spen_usp")
    val inserted = MutableStateFlow<Boolean?>(null)
    val thermal = MutableStateFlow<Int?>(null)
    val headsetLevel = MutableStateFlow<Int?>(null)
}

internal class PenState {
    var inserted: Boolean? = null
        private set

    fun changed(value: Boolean?, sticky: Boolean): Boolean {
        if (value == null || value == inserted) return false
        inserted = value
        return !sticky
    }
}

/** Only the physical pen switch and Android thermal status. No stylus input data. */
internal class GalaxyEvents(private val context: Context) {
    private val pen = PenState()
    private var active = false
    private var removeThermal: (() -> Unit)? = null
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!active || intent.action != PEN_INSERT) return
            @Suppress("DEPRECATION")
            val value = runCatching { intent.extras?.get("penInsert") as? Boolean }.getOrNull() ?: return
            val changed = pen.changed(value, isInitialStickyBroadcast)
            GalaxyDevice.inserted.value = value
            if (changed && SettingsRepo.current.galaxyPenEvents && IslandBus.screenOn.value) {
                IslandBus.post(Notice("S Pen", if (value) tr("Вставлено", "Pen inserted") else tr("Извлечено", "Pen removed"),
                    Icons.Rounded.Edit, if (value) Tints.Green else Tints.Blue))
            }
        }
    }

    fun start() {
        active = true
        if (GalaxyDevice.hasPen(context)) runCatching {
            ContextCompat.registerReceiver(context, receiver, IntentFilter(PEN_INSERT), ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        if (Build.VERSION.SDK_INT >= 29) runCatching { observeThermal() }
    }

    @RequiresApi(29)
    private fun observeThermal() {
        val power = context.getSystemService(PowerManager::class.java) ?: return
        GalaxyDevice.thermal.value = power.currentThermalStatus
        val listener = PowerManager.OnThermalStatusChangedListener { level ->
            if (active) {
                val before = GalaxyDevice.thermal.value
                GalaxyDevice.thermal.value = level
                if (before != null && before < PowerManager.THERMAL_STATUS_SEVERE &&
                    level >= PowerManager.THERMAL_STATUS_SEVERE && IslandBus.screenOn.value &&
                    SettingsRepo.current.galaxyThermalEvents) {
                    IslandBus.post(Notice(tr("Высокая температура", "Thermal throttling"), null,
                        Icons.Rounded.Warning, Tints.Orange))
                }
            }
        }
        power.addThermalStatusListener(context.mainExecutor, listener)
        removeThermal = { power.removeThermalStatusListener(listener) }
    }

    fun stop() {
        active = false
        runCatching { context.unregisterReceiver(receiver) }
        runCatching { removeThermal?.invoke() }
        GalaxyDevice.inserted.value = null
        GalaxyDevice.thermal.value = null
        GalaxyDevice.headsetLevel.value = null
    }

    private companion object { const val PEN_INSERT = "com.samsung.pen.INSERT" }
}
