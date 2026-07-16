package com.yuanbao.life.data.repository

import androidx.room.withTransaction
import com.yuanbao.life.backup.LifeBackupCodec
import com.yuanbao.life.data.db.LifeDatabase
import com.yuanbao.life.data.entity.LifeRecordEntity
import com.yuanbao.life.domain.model.LifeCategory
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

class LifeRepository(private val database: LifeDatabase) {
    private val dao = database.recordDao()

    fun observeAll(): Flow<List<LifeRecordEntity>> = dao.observeAll()

    suspend fun get(id: Long): LifeRecordEntity? = dao.getById(id)

    suspend fun save(record: LifeRecordEntity): Long {
        require(record.title.isNotBlank()) { "名称不能为空" }
        if (record.category == LifeCategory.WEIGHT) {
            require(record.numericValue != null && record.numericValue > 0) { "体重需要是大于 0 的数字" }
        }
        return if (record.id == 0L) dao.insert(record) else {
            dao.update(record)
            record.id
        }
    }

    suspend fun delete(id: Long) {
        dao.getById(id)?.let { dao.delete(it) }
    }

    suspend fun deleteAll(ids: Collection<Long>) {
        for (id in ids) {
            delete(id)
        }
    }

    suspend fun exportBackup(now: LocalDateTime = LocalDateTime.now()): String {
        return LifeBackupCodec.encode(dao.getAllNow(), now)
    }

    suspend fun importBackupOverwrite(json: String) {
        val records = LifeBackupCodec.decode(json)
        database.withTransaction {
            dao.deleteAll()
            dao.insertAll(records)
        }
    }
}
