package com.yuanbao.schedule.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.usecase.TodoRecurrence
import com.yuanbao.schedule.worker.ReminderWorker
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(todo: TodoEntity, now: LocalDateTime = LocalDateTime.now()): Boolean {
        cancel(todo.id)
        val remindAt = TodoRecurrence.nextReminderAt(todo, now)
        if (remindAt == null) return false

        val triggerMillis = remindAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(context, ReminderReceiver::class.java).putExtra(ReminderReceiver.EXTRA_TODO_ID, todo.id)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            todo.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            return true
        }

        val delay = Duration.between(now, remindAt).toMillis().coerceAtLeast(0)
        val work = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(Data.Builder().putLong(ReminderWorker.KEY_TODO_ID, todo.id).build())
            .addTag(reminderTag(todo.id))
            .build()
        WorkManager.getInstance(context).enqueue(work)
        return false
    }

    fun cancel(todoId: Long) {
        val intent = Intent(context, ReminderReceiver::class.java).putExtra(ReminderReceiver.EXTRA_TODO_ID, todoId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            todoId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        WorkManager.getInstance(context).cancelAllWorkByTag(reminderTag(todoId))
        NotificationHelper.cancel(context, todoId)
    }

    private fun reminderTag(todoId: Long): String = "todo_reminder_$todoId"
}
