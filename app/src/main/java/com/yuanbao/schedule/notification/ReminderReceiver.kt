package com.yuanbao.schedule.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.yuanbao.schedule.AppGraph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val todoId = intent.getLongExtra(EXTRA_TODO_ID, -1L)
        if (todoId <= 0L) return
        AppGraph.init(context)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val todo = AppGraph.repository.getTodo(todoId)
            if (todo != null && !todo.isCompleted) {
                NotificationHelper.showTodoReminder(context, todo)
                AppGraph.reminderScheduler.schedule(todo)
            }
            pending.finish()
        }
    }

    companion object {
        const val EXTRA_TODO_ID = "todo_id"
    }
}
