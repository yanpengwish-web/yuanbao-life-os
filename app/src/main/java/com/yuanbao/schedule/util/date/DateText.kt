package com.yuanbao.schedule.util.date

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val dateFormatter = DateTimeFormatter.ofPattern("M月d日")
private val fullDateFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日")
private val dateTimeFormatter = DateTimeFormatter.ofPattern("M月d日 HH:mm")

fun LocalDate.shortText(): String = format(dateFormatter)
fun LocalDate.fullText(): String = format(fullDateFormatter)
fun LocalDateTime.shortText(): String = format(dateTimeFormatter)

fun dateRangeText(start: LocalDate, end: LocalDate): String {
    return if (start == end) start.shortText() else "${start.shortText()} - ${end.shortText()}"
}
