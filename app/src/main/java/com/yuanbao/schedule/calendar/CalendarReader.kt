package com.yuanbao.schedule.calendar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class CalendarReader(private val context: Context) {
    fun canReadCalendar(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun readEvents(start: LocalDate, end: LocalDate): List<CalendarEvent> {
        if (!canReadCalendar()) return emptyList()
        val zone = ZoneId.systemDefault()
        val beginMillis = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = end.atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(beginMillis.toString())
            .appendPath(endMillis.toString())
            .build()
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.ALL_DAY
        )
        return context.contentResolver.query(
            uri,
            projection,
            null,
            null,
            "${CalendarContract.Instances.BEGIN} ASC"
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val title = cursor.getString(1).orEmpty().ifBlank { "本地日历事件" }
                    val begin = Instant.ofEpochMilli(cursor.getLong(2)).atZone(zone).toLocalDateTime()
                    val finish = Instant.ofEpochMilli(cursor.getLong(3)).atZone(zone).toLocalDateTime()
                    val description = cursor.getString(4)
                    val calendarName = cursor.getString(5)
                    val allDay = cursor.getInt(6) == 1
                    add(
                        CalendarEvent(
                            id = id,
                            title = title,
                            begin = begin,
                            end = finish,
                            description = description,
                            calendarName = calendarName,
                            allDay = allDay,
                            kind = inferKind(title, description, calendarName)
                        )
                    )
                }
            }
        }.orEmpty()
    }

    private fun inferKind(title: String, description: String?, calendarName: String?): CalendarEventKind {
        val text = listOfNotNull(title, description, calendarName).joinToString(" ").lowercase()
        return when {
            listOf("生日", "birthday").any(text::contains) -> CalendarEventKind.BIRTHDAY
            listOf("纪念", "anniversary").any(text::contains) -> CalendarEventKind.ANNIVERSARY
            listOf("倒数", "倒计时", "countdown").any(text::contains) -> CalendarEventKind.COUNTDOWN
            else -> CalendarEventKind.SCHEDULE
        }
    }
}
