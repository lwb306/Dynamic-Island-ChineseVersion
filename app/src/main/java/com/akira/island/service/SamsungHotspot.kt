package com.akira.island.service

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import android.os.SystemClock
import com.akira.island.core.IslandBus
import com.akira.island.data.SettingsRepo
import com.akira.island.face.FaceAvailability
import com.akira.island.face.FaceUnlockState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import rikka.shizuku.Shizuku

internal object SamsungHotspot {
    val detailsVisible = MutableStateFlow(false)

    fun observe(context: Context) = IslandBus.scope.launch {
        val enabled = SettingsRepo.state.map { it.enabled && it.evHotspot && it.samsungHotspotCount }.distinctUntilChanged()
        val sharing = HotspotMonitor.state.map { it.enabled == true }.distinctUntilChanged()
        // Reuse the existing Shizuku permission and binder lifecycle, independent of face events.
        combine(enabled, sharing, IslandBus.screenOn, IslandBus.locked, FaceUnlockState.revision) {
                optIn, active, screen, locked, _ ->
            optIn && active && screen && !locked && FaceUnlockState.access() == FaceAvailability.CONNECTING
        }.distinctUntilChanged().collectLatest { ready ->
            HotspotMonitor.onQuery(null)
            if (!ready) return@collectLatest
            var last = -1L
            suspend fun refresh() {
                val now = SystemClock.elapsedRealtime()
                if (last >= 0 && now - last < 5_000) return
                last = now
                val before = HotspotMonitor.state.value
                val count = query(context)
                // Do not overwrite a newer station broadcast with an older snapshot.
                if (HotspotMonitor.state.value == before) HotspotMonitor.onQuery(count)
            }
            refresh()
            detailsVisible.collectLatest { visible ->
                while (visible && isActive) {
                    refresh()
                    delay(15_000)
                }
            }
        }
    }

    private suspend fun query(context: Context): Int? {
        val args = Shizuku.UserServiceArgs(ComponentName(context, HotspotCountService::class.java))
            .tag("island-hotspot-count").version(1).daemon(false).debuggable(false).processNameSuffix("hotspot_count")
        val source = CompletableDeferred<IHotspotCount?>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                source.complete(IHotspotCount.Stub.asInterface(binder))
            }
            override fun onServiceDisconnected(name: ComponentName) { source.complete(null) }
        }
        return try {
            Shizuku.bindUserService(args, connection)
            val reader = withTimeoutOrNull(6_000L) { source.await() } ?: return null
            withContext(Dispatchers.IO) { reader.readCount().takeIf { it in 0..999 } }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            runCatching { Shizuku.unbindUserService(args, connection, true) }
        }
    }
}
