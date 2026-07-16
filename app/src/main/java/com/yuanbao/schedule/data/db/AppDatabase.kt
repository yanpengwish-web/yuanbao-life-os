package com.yuanbao.schedule.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.yuanbao.schedule.data.dao.NoteDao
import com.yuanbao.schedule.data.dao.TodoDao
import com.yuanbao.schedule.data.entity.NoteEntity
import com.yuanbao.schedule.data.entity.TodoEntity

@Database(
    entities = [TodoEntity::class, NoteEntity::class],
    version = 5,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
    abstract fun noteDao(): NoteDao
}
