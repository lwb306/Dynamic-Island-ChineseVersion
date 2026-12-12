package com.akira.island.service

import android.content.Context
import android.net.TetheringInterface
import android.net.TetheringManager
import androidx.annotation.RequiresApi

/** Keep only Wi-Fi tethering interfaces, excluding USB, Bluetooth and the upstream network. */
@RequiresApi(36)
internal object WifiTethering {
    fun observe(context: Context, changed: (Set<String>) -> Unit): () -> Unit {
        val manager = checkNotNull(context.getSystemService(TetheringManager::class.java))
        val callback = object : TetheringManager.TetheringEventCallback {
            var listening = true
            override fun onTetheredInterfacesChanged(interfaces: Set<TetheringInterface>) {
                if (listening) changed(interfaces.filter { it.type == TetheringManager.TETHERING_WIFI }
                    .mapTo(linkedSetOf()) { it.getInterface() })
            }
        }
        manager.registerTetheringEventCallback(context.mainExecutor, callback)
        return {
            callback.listening = false
            manager.unregisterTetheringEventCallback(callback)
        }
    }
}
