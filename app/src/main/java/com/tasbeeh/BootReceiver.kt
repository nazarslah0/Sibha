package com.tasbeeh
import android.content.*
import android.provider.Settings
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED || !Settings.canDrawOverlays(c)) return
        val result = goAsync()
        appScope.launch {
            try {
                if (c.data.data.first()[RUNNING] == true) c.startForegroundService(Intent(c, OverlayService::class.java))
            } finally { result.finish() }
        }
    }
}
