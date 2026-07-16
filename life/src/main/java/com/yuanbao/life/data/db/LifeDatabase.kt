package com.yuanbao.life.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.yuanbao.life.data.dao.LifeRecordDao
import com.yuanbao.life.data.entity.LifeRecordEntity

@Database(
    entities = [LifeRecordEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class LifeDatabase : RoomDatabase() {
    abstract fun recordDao(): LifeRecordDao
}
