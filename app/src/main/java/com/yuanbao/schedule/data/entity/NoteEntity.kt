package com.yuanbao.schedule.data.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey
    val id: Long = SINGLE_NOTE_ID,
    @ColumnInfo(defaultValue = "''")
    val title: String = "",
    @ColumnInfo(defaultValue = "'SQUARE'")
    val category: String = "SQUARE",
    val content: String = "",
    val backgroundArgb: Int = 0xFFFFFBFE.toInt(),
    val imageUri: String? = null,
    @ColumnInfo(defaultValue = "'[]'")
    val imagesJson: String = "[]",
    val drawingJson: String = "[]",
    @ColumnInfo(defaultValue = "'{}'")
    val textStyleJson: String = "{}",
    @ColumnInfo(defaultValue = "'[]'")
    val floatingTextJson: String = "[]",
    @ColumnInfo(defaultValue = "'1970-01-01T00:00'")
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now()
) {
    companion object {
        const val SINGLE_NOTE_ID = 1L
    }
}
