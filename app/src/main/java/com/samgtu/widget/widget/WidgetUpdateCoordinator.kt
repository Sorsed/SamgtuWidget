package com.samgtu.widget.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.glance.appwidget.updateAll
import com.samgtu.widget.SamgtuApp
import com.samgtu.widget.domain.logic.LessonTimelineCalculator
import com.samgtu.widget.domain.logic.WidgetTimelineState

object WidgetUpdateCoordinator {

    private const val ALARM_REQUEST_CODE = 4042

    suspend fun refreshWidgetAndScheduleBoundary(context: Context) {
        val appContext = context.applicationContext
        SamgtuWidget().updateAll(appContext)

        val snapshot = SamgtuApp.container(appContext).repository.getSnapshot()
        val timeline = LessonTimelineCalculator.compute(
            currentWeek = snapshot.currentWeek,
            nextWeek = snapshot.nextWeek,
            groupName = snapshot.selectedGroup?.name,
            hidePe = snapshot.hidePe,
            hiddenDisciplines = snapshot.hiddenDisciplines,
        )

        val nextBoundaryMs = (timeline as? WidgetTimelineState.Ready)?.nextBoundaryEpochMillis
        if (nextBoundaryMs != null) {
            scheduleBoundaryAlarm(appContext, nextBoundaryMs)
        } else {
            cancelBoundaryAlarm(appContext)
        }
    }

    private fun scheduleBoundaryAlarm(context: Context, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildBoundaryPendingIntent(context)
        val safeTriggerAt = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L)

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                safeTriggerAt,
                pendingIntent,
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                safeTriggerAt,
                pendingIntent,
            )
        }
    }

    private fun cancelBoundaryAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildBoundaryPendingIntent(context))
    }

    private fun buildBoundaryPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WidgetBoundaryReceiver::class.java).apply {
            action = WidgetBoundaryReceiver.ACTION_BOUNDARY_TICK
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
