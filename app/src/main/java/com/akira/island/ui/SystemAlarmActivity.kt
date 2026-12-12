package com.akira.island.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import com.akira.island.core.system.AlarmCreationDispatch
import com.akira.island.core.system.openAlarmCreation

/** Dedicated input window; never focus or repurpose the running island/notification windows. */
internal class SystemAlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IslandTheme(followSystem = true) {
                AppSystemBars()
                var failure by remember { mutableStateOf<String?>(null) }
                SystemAlarmDialog(onDismiss = { finish() }, error = failure, onConfirm = { request ->
                    when (openAlarmCreation(this, request, "选择时钟应用")) {
                        AlarmCreationDispatch.OPENED_CLOCK -> finish()
                        AlarmCreationDispatch.UNAVAILABLE -> failure = "没有可用的时钟应用。"
                        AlarmCreationDispatch.FAILED -> failure = "无法打开时钟，请重试。"
                    }
                })
            }
        }
    }
}
