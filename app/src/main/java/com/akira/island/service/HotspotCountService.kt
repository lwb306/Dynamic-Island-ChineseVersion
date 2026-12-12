package com.akira.island.service

import android.content.Context
import android.os.Binder
import android.os.Process
import androidx.annotation.Keep
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/** One fixed query under Shizuku's ADB backend. Only an aggregate integer crosses Binder. */
@Keep
class HotspotCountService(context: Context) : IHotspotCount.Stub() {
    private val owner = context.applicationInfo.uid

    private fun checkCaller() {
        check(Binder.getCallingUid() == owner || Binder.getCallingUid() == 2000)
    }

    @Synchronized override fun readCount(): Int {
        checkCaller()
        if (Process.myUid() != 2000) return -1
        return runCatching {
            val process = ProcessBuilder("/system/bin/sh", "-c",
                "/system/bin/dumpsys -t 2 sem_wifi | /system/bin/grep -ioE 'NumOfClientsConnected[: ]+[0-9]+' | /system/bin/head -1")
                .redirectError(File("/dev/null")).start()
            try {
                if (!process.waitFor(4, TimeUnit.SECONDS) || process.exitValue() != 0) return -1
                process.inputStream.bufferedReader().use { parseSamsungCount(it.readLine()) } ?: -1
            } finally {
                process.destroy()
            }
        }.getOrDefault(-1)
    }

    override fun destroy() {
        checkCaller()
        exitProcess(0)
    }
}
