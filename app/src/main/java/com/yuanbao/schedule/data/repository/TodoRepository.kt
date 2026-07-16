package com.yuanbao.schedule.data.repository

import androidx.room.withTransaction
import com.yuanbao.schedule.backup.BackupCodec
import com.yuanbao.schedule.data.db.AppDatabase
import com.yuanbao.schedule.data.entity.NoteEntity
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.usecase.CompletionRules
import com.yuanbao.schedule.domain.usecase.DateRangeFilter
import com.yuanbao.schedule.domain.usecase.TodoDateRollover
import com.yuanbao.schedule.domain.usecase.TodoRecurrence
import com.yuanbao.schedule.domain.model.TodoRepeatType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime

class TodoRepository(private val db: AppDatabase) {
    private val dao = db.todoDao()
    private val noteDao = db.noteDao()

    fun observeAll(): Flow<List<TodoEntity>> = dao.observeAll()
    fun observeActive(): Flow<List<TodoEntity>> = dao.observeActive()
    fun observeCompleted(): Flow<List<TodoEntity>> = dao.observeCompleted()
    fun observeTodo(id: Long): Flow<TodoEntity?> = dao.observeById(id)
    fun observeNotes(): Flow<List<NoteEntity>> = noteDao.observeAll()

    fun observeToday(today: LocalDate): Flow<List<TodoEntity>> {
        return observeActive().map { todos -> todos.filter { DateRangeFilter.isVisibleOn(it, today) } }
    }

    suspend fun getTodo(id: Long): TodoEntity? = dao.getById(id)
    suspend fun getAllNow(): List<TodoEntity> = dao.getAllNow()

    suspend fun save(todo: TodoEntity): Long {
        require(todo.title.isNotBlank()) { "名称不能为空" }
        require(!todo.endDate.isBefore(todo.startDate)) { "日期范围不能反向" }
        require(!todo.remindEnabled || todo.remindAt != null) { "开启提醒时必须选择提醒时间" }
        require(!todo.alarmReminderEnabled || todo.remindEnabled) { "闹铃提醒需要先开启提醒" }
        require(todo.repeatType == TodoRepeatType.OFF || todo.startDate == todo.endDate) {
            "循环待办仅支持单日日期"
        }
        return if (todo.id == 0L) dao.insert(todo) else {
            dao.update(todo)
            todo.id
        }
    }

    suspend fun complete(todoId: Long, now: LocalDateTime = LocalDateTime.now()): TodoEntity? {
        val source = dao.getById(todoId) ?: return null
        dao.update(CompletionRules.complete(source, now))
        if (source.repeatType == TodoRepeatType.OFF) return null

        val nextDate = TodoRecurrence.nextOccurrenceAfter(source, now.toLocalDate()) ?: return null
        val next = source.copy(
            id = 0,
            startDate = nextDate,
            endDate = nextDate,
            remindAt = source.remindAt?.toLocalTime()?.atDate(nextDate),
            isCompleted = false,
            completedAt = null,
            createdAt = now,
            updatedAt = now
        )
        return dao.getById(dao.insert(next))
    }

    suspend fun deletePhysically(todoId: Long) {
        dao.getById(todoId)?.let { dao.delete(it) }
    }

    suspend fun completeAll(todoIds: Collection<Long>, now: LocalDateTime = LocalDateTime.now()): List<TodoEntity> {
        return todoIds.mapNotNull { complete(it, now) }
    }

    suspend fun deleteAll(todoIds: Collection<Long>) {
        for (todoId in todoIds) {
            deletePhysically(todoId)
        }
    }

    suspend fun rolloverOverdue(today: LocalDate, now: LocalDateTime): List<TodoEntity> {
        val changed = dao.getOverdueActive(today).map { TodoDateRollover.roll(it, today, now) }
        changed.forEach { dao.update(it) }
        return changed
    }

    suspend fun saveNote(note: NoteEntity) {
        noteDao.upsert(note)
    }

    suspend fun deleteNotes(noteIds: Collection<Long>) {
        if (noteIds.isNotEmpty()) noteDao.deleteByIds(noteIds)
    }

    suspend fun exportBackup(now: LocalDateTime = LocalDateTime.now()): String {
        return BackupCodec.encode(dao.getAllNow(), noteDao.getAllNow(), now)
    }

    suspend fun importBackupOverwrite(json: String) {
        val payload = BackupCodec.decodePayload(json)
        db.withTransaction {
            dao.deleteAll()
            dao.insertAll(payload.todos)
            noteDao.deleteAll()
            noteDao.upsertAll(payload.notes)
        }
    }
}
