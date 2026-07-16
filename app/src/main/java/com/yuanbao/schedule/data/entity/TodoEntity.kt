package com.yuanbao.schedule.data.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import com.yuanbao.schedule.domain.model.TodoQuadrant
import com.yuanbao.schedule.domain.model.TodoRepeatType
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String? = null,
    val quadrant: TodoQuadrant = TodoQuadrant.IMPORTANT,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val remindEnabled: Boolean = false,
    val remindAt: LocalDateTime? = null,
    @ColumnInfo(defaultValue = "0")
    val alarmReminderEnabled: Boolean = false,
    val isCompleted: Boolean = false,
    val completedAt: LocalDateTime? = null,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
    val colorIndex: Int = 0,
    @ColumnInfo(defaultValue = "'OFF'")
    val repeatType: TodoRepeatType = TodoRepeatType.OFF,
    @ColumnInfo(defaultValue = "''")
    val repeatDays: String = "",
    val repeatDayOfMonth: Int? = null,
    val repeatMonth: Int? = null,
    val repeatMonthDay: Int? = null,
    @ColumnInfo(defaultValue = "0")
    val rolloverDays: Int = 0
)
