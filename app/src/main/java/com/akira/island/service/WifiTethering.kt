package com.akira.island.service

import android.content.Context
import android.net.TetheringInterface
import android.net.TetheringManager
import androidx.annotation.RequiresApi

/** Observe only the tethering type. USB debugging, USB tethering and Bluetooth are not Wi-Fi. */
@RequiresApi(36)
internal object WifiTethering {
    fun observe(context: Context, changed: (Boolean) -> Unit): () -> Unit {
        val manager = checkNotNull(context.getSystemService(TetheringManager::class.java))
        val callback = object : TetheringManager.TetheringEventCallback {
            var listening = true
            override fun onTetheredInterfacesChanged(interfaces: Set<TetheringInterface>) {
                if (listening) changed(interfaces.any { it.type == TetheringManager.TETHERING_WIFI })
            }
        }
        manager.registerTetheringEventCallback(context.mainExecutor, callback)
        return {
            callback.listening = false
            manager.unregisterTetheringEventCallback(callback)
        }
    }
}
