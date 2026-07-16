package com.yuanbao.life.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.yuanbao.life.data.entity.LifeRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeRecordDao {
    @Query("SELECT * FROM life_records ORDER BY occurredAt DESC, updatedAt DESC")
    fun observeAll(): Flow<List<LifeRecordEntity>>

    @Query("SELECT * FROM life_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): LifeRecordEntity?

    @Query("SELECT * FROM life_records ORDER BY occurredAt DESC, updatedAt DESC")
    suspend fun getAllNow(): List<LifeRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: LifeRecordEntity): Long

    @Update
    suspend fun update(record: LifeRecordEntity)

    @Delete
    suspend fun delete(record: LifeRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<LifeRecordEntity>)

    @Query("DELETE FROM life_records")
    suspend fun deleteAll()
}
