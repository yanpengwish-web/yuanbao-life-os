package com.yuanbao.schedule.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class MainTab(val label: String) {
    DAY("日视图"),
    WEEK("周视图"),
    MONTH("月视图"),
    QUADRANT("四象限"),
    NOTE("笔记")
}

enum class PomodoroStyle(val label: String) {
    CLASSIC("经典圆环"),
    MINIMAL("极简细线"),
    SEGMENTED("分段刻度")
}

enum class PomodoroColor(val label: String, val argb: Long) {
    MINT("薄荷绿", 0xFF8FB9A9),
    MIST_BLUE("雾霾蓝", 0xFF91AFC0),
    DUSTY_ROSE("灰粉", 0xFFC19B9F),
    PALE_GOLD("浅金", 0xFFC0AE82),
    LAVENDER("浅紫", 0xFFAAA0BC),
    SAGE("鼠尾草", 0xFF9AAA8D),
    PEARL("珍珠白", 0xFFD9DEDC)
}

data class ScheduleSettings(
    val visibleTabs: Set<MainTab> = MainTab.entries.toSet(),
    val readLocalCalendar: Boolean = false,
    val pomodoroStyle: PomodoroStyle = PomodoroStyle.CLASSIC,
    val pomodoroRingColor: PomodoroColor = PomodoroColor.MINT,
    val pomodoroContentColor: PomodoroColor = PomodoroColor.PEARL
) {
    fun isVisible(tab: MainTab): Boolean = tab in visibleTabs
}

class SettingsRepository(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val mutableSettings = MutableStateFlow(load())
    val settings: StateFlow<ScheduleSettings> = mutableSettings.asStateFlow()

    fun setTabVisible(tab: MainTab, visible: Boolean): Boolean {
        val current = mutableSettings.value
        val updatedTabs = if (visible) current.visibleTabs + tab else current.visibleTabs - tab
        if (updatedTabs.isEmpty()) return false
        preferences.edit().putBoolean(tab.key(), visible).apply()
        mutableSettings.value = current.copy(visibleTabs = updatedTabs)
        return true
    }

    fun setReadLocalCalendar(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_READ_CALENDAR, enabled).apply()
        mutableSettings.value = mutableSettings.value.copy(readLocalCalendar = enabled)
    }

    fun setPomodoroStyle(style: PomodoroStyle) {
        preferences.edit().putString(KEY_POMODORO_STYLE, style.name).apply()
        mutableSettings.value = mutableSettings.value.copy(pomodoroStyle = style)
    }

    fun setPomodoroRingColor(color: PomodoroColor) {
        preferences.edit().putString(KEY_POMODORO_RING_COLOR, color.name).apply()
        mutableSettings.value = mutableSettings.value.copy(pomodoroRingColor = color)
    }

    fun setPomodoroContentColor(color: PomodoroColor) {
        preferences.edit().putString(KEY_POMODORO_CONTENT_COLOR, color.name).apply()
        mutableSettings.value = mutableSettings.value.copy(pomodoroContentColor = color)
    }

    private fun load(): ScheduleSettings {
        val tabs = MainTab.entries.filterTo(mutableSetOf()) { tab ->
            preferences.getBoolean(tab.key(), true)
        }.ifEmpty { mutableSetOf(MainTab.DAY) }
        val style = preferences.getString(KEY_POMODORO_STYLE, null)
            ?.let { runCatching { PomodoroStyle.valueOf(it) }.getOrNull() }
            ?: PomodoroStyle.CLASSIC
        val ringColor = preferences.enumValue(KEY_POMODORO_RING_COLOR, PomodoroColor.MINT)
        val contentColor = preferences.enumValue(KEY_POMODORO_CONTENT_COLOR, PomodoroColor.PEARL)
        return ScheduleSettings(
            visibleTabs = tabs,
            readLocalCalendar = preferences.getBoolean(KEY_READ_CALENDAR, false),
            pomodoroStyle = style,
            pomodoroRingColor = ringColor,
            pomodoroContentColor = contentColor
        )
    }

    private inline fun <reified T : Enum<T>> android.content.SharedPreferences.enumValue(
        key: String,
        fallback: T
    ): T {
        return getString(key, null)?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
    }

    private fun MainTab.key(): String = "tab_" + name.lowercase()

    private companion object {
        const val PREFERENCES_NAME = "schedule_settings"
        const val KEY_READ_CALENDAR = "read_local_calendar"
        const val KEY_POMODORO_STYLE = "pomodoro_style"
        const val KEY_POMODORO_RING_COLOR = "pomodoro_ring_color"
        const val KEY_POMODORO_CONTENT_COLOR = "pomodoro_content_color"
    }
}
