package com.samgtu.widget.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.samgtu.widget.work.ScheduleSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WidgetBoundaryReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent?.action

        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (action == Intent.ACTION_BOOT_COMPLETED) {
                    ScheduleSyncWorker.schedulePeriodic(appContext)
                }
                WidgetUpdateCoordinator.refreshWidgetAndScheduleBoundary(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_BOUNDARY_TICK = "com.samgtu.widget.ACTION_BOUNDARY_TICK"
    }
}
