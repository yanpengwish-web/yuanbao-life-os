package com.yuanbao.life.util.date

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val dateFormatter = DateTimeFormatter.ofPattern("M月d日")
private val dateTimeFormatter = DateTimeFormatter.ofPattern("M月d日 HH:mm")
private val editorDateFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日")

fun LocalDate.lifeDateText(): String = format(dateFormatter)
fun LocalDateTime.lifeDateText(): String = toLocalDate().lifeDateText()
fun LocalDateTime.lifeDateTimeText(): String = format(dateTimeFormatter)
fun LocalDate.editorDateText(): String = format(editorDateFormatter)
