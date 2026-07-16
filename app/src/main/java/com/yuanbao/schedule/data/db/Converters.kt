package com.yuanbao.schedule.data.db

import androidx.room.TypeConverter
import com.yuanbao.schedule.domain.model.TodoQuadrant
import com.yuanbao.schedule.domain.model.TodoRepeatType
import java.time.LocalDate
import java.time.LocalDateTime

class Converters {
    @TypeConverter
    fun localDateToString(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun stringToLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun localDateTimeToString(value: LocalDateTime?): String? = value?.toString()

    @TypeConverter
    fun stringToLocalDateTime(value: String?): LocalDateTime? = value?.let(LocalDateTime::parse)

    @TypeConverter
    fun quadrantToString(value: TodoQuadrant?): String? = value?.name

    @TypeConverter
    fun stringToQuadrant(value: String?): TodoQuadrant? = value?.let(TodoQuadrant::valueOf)

    @TypeConverter
    fun repeatTypeToString(value: TodoRepeatType?): String? = value?.name

    @TypeConverter
    fun stringToRepeatType(value: String?): TodoRepeatType? = value?.let(TodoRepeatType::valueOf)
}
