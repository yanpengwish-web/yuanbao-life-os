package com.yuanbao.schedule.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.yuanbao.schedule.AppGraph
import com.yuanbao.schedule.notification.NotificationHelper

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        AppGraph.init(applicationContext)
        val todoId = inputData.getLong(KEY_TODO_ID, -1L)
        val todo = AppGraph.repository.getTodo(todoId)
        if (todo != null && !todo.isCompleted) {
            NotificationHelper.showTodoReminder(applicationContext, todo)
            AppGraph.reminderScheduler.schedule(todo)
        }
        return Result.success()
    }

    companion object {
        const val KEY_TODO_ID = "todo_id"
    }
}
