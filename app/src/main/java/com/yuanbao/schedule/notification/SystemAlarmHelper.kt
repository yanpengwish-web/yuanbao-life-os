package com.yuanbao.schedule.notification

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import com.yuanbao.schedule.data.entity.TodoEntity

object SystemAlarmHelper {
    fun launch(context: Context, todo: TodoEntity): Boolean {
        val remindAt = todo.remindAt ?: return false
        val intent = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_MESSAGE, todo.title)
            .putExtra(AlarmClock.EXTRA_HOUR, remindAt.hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, remindAt.minute)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
