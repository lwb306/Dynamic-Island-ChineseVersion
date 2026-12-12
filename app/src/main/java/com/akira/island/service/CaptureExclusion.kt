package com.akira.island.service

import android.os.Build
import android.view.SurfaceControl
import android.view.View
import androidx.annotation.RequiresApi
import org.lsposed.hiddenapibypass.LSPass

/** Only the island's own drawing surface is excluded. The underlying app stays visible. */
internal class CaptureExclusion {
    private var applied: Boolean? = null
    private var mayBeExcluded = false

    fun reset() {
        applied = null
    }

    fun update(view: View, exclude: Boolean) {
        if (Build.VERSION.SDK_INT < 31 || applied == exclude || !view.isAttachedToWindow) return
        if (!exclude && !mayBeExcluded) return
        val root = view.rootSurfaceControl ?: return
        runCatching {
            val surface = LSPass.invoke(root.javaClass, root, "getSurfaceControl") as SurfaceControl
            if (!surface.isValid) return
            applyToSurface(surface, exclude)
            mayBeExcluded = exclude
            applied = exclude
        }.onFailure {
            applied = exclude
            android.util.Log.w("IslandCapture", "Capture exclusion unavailable", it)
        }
    }

    @RequiresApi(31)
    private fun applyToSurface(surface: SurfaceControl, exclude: Boolean) {
        SurfaceControl.Transaction().use { transaction ->
            LSPass.invoke(SurfaceControl.Transaction::class.java, transaction, "setSkipScreenshot", surface, exclude)
            transaction.apply()
        }
    }
}
