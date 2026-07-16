package com.yuanbao.schedule.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.yuanbao.schedule.AppGraph
import com.yuanbao.schedule.MainActivity
import com.yuanbao.schedule.R
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.model.TodoQuadrant
import com.yuanbao.schedule.domain.usecase.DateRangeFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

abstract class BaseScheduleWidgetProvider : AppWidgetProvider() {
    protected abstract fun render(context: Context, todos: List<TodoEntity>): RemoteViews
    internal fun createViews(context: Context, todos: List<TodoEntity>): RemoteViews = render(context, todos)

    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                AppGraph.init(context)
                val todos = AppGraph.repository.getAllNow()
                widgetIds.forEach { widgetId ->
                    manager.updateAppWidget(widgetId, render(context, todos).withOpenApp(context, widgetId))
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

}

class TodayWidgetProvider : BaseScheduleWidgetProvider() {
    override fun render(context: Context, todos: List<TodoEntity>): RemoteViews {
        val today = LocalDate.now()
        val visible = todos.filter { DateRangeFilter.isVisibleOn(it, today) }.take(3)
        return RemoteViews(context.packageName, R.layout.widget_today).apply {
            setTextViewText(
                R.id.widget_title,
                today.format(DateTimeFormatter.ofPattern("M月d日 EEE", Locale.SIMPLIFIED_CHINESE))
            )
            val lineIds = intArrayOf(R.id.widget_line_1, R.id.widget_line_2, R.id.widget_line_3)
            lineIds.forEachIndexed { index, id ->
                val todo = visible.getOrNull(index)
                setViewVisibility(id, if (todo == null) View.GONE else View.VISIBLE)
                todo?.let { setTextViewText(id, "• " + it.title) }
            }
            setViewVisibility(R.id.widget_empty, if (visible.isEmpty()) View.VISIBLE else View.GONE)
        }
    }
}

class CompactWidgetProvider : BaseScheduleWidgetProvider() {
    override fun render(context: Context, todos: List<TodoEntity>): RemoteViews {
        val todayTodos = todos.filter { DateRangeFilter.isVisibleOn(it, LocalDate.now()) }
        return RemoteViews(context.packageName, R.layout.widget_compact).apply {
            setTextViewText(R.id.widget_count, "今日 ${todayTodos.size} 项")
            setTextViewText(R.id.widget_next, todayTodos.firstOrNull()?.title ?: "今天暂无待办")
        }
    }
}

class QuadrantWidgetProvider : BaseScheduleWidgetProvider() {
    override fun render(context: Context, todos: List<TodoEntity>): RemoteViews {
        val todayTodos = todos.filter { DateRangeFilter.isVisibleOn(it, LocalDate.now()) }
        fun count(quadrant: TodoQuadrant) = todayTodos.count { it.quadrant == quadrant }
        return RemoteViews(context.packageName, R.layout.widget_quadrant).apply {
            setTextViewText(R.id.widget_urgent, "急  ${count(TodoQuadrant.URGENT)}")
            setTextViewText(R.id.widget_important, "重  ${count(TodoQuadrant.IMPORTANT)}")
            setTextViewText(R.id.widget_slow, "缓  ${count(TodoQuadrant.SLOW)}")
            setTextViewText(R.id.widget_light, "轻  ${count(TodoQuadrant.LIGHT)}")
        }
    }
}

object WidgetUpdater {
    fun requestUpdate(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            AppGraph.init(appContext)
            val todos = AppGraph.repository.getAllNow()
            val manager = AppWidgetManager.getInstance(appContext)
            val providers = listOf(
                TodayWidgetProvider() to TodayWidgetProvider::class.java,
                CompactWidgetProvider() to CompactWidgetProvider::class.java,
                QuadrantWidgetProvider() to QuadrantWidgetProvider::class.java
            )
            providers.forEach { (provider, providerClass) ->
                val ids = manager.getAppWidgetIds(ComponentName(appContext, providerClass))
                ids.forEach { widgetId ->
                    manager.updateAppWidget(
                        widgetId,
                        provider.createViews(appContext, todos).withOpenApp(appContext, widgetId)
                    )
                }
            }
        }
    }
}

private fun RemoteViews.withOpenApp(context: Context, widgetId: Int): RemoteViews {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
        context,
        widgetId,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    setOnClickPendingIntent(R.id.widget_root, pendingIntent)
    return this
}
