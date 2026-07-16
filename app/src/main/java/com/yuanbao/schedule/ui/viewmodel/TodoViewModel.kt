package com.yuanbao.schedule.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.data.entity.NoteEntity
import com.yuanbao.schedule.data.repository.TodoRepository
import com.yuanbao.schedule.notification.ReminderScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class TodoViewModel(
    private val repository: TodoRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {
    val activeTodos: StateFlow<List<TodoEntity>> = repository.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val completedTodos: StateFlow<List<TodoEntity>> = repository.observeCompleted()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allTodos: StateFlow<List<TodoEntity>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val messages = MutableSharedFlow<String>()

    init {
        viewModelScope.launch {
            val changed = repository.rolloverOverdue(LocalDate.now(), LocalDateTime.now())
            changed.forEach { reminderScheduler.schedule(it) }
        }
    }

    fun save(todo: TodoEntity, scheduleReminder: Boolean = true, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.save(todo) }
                .onSuccess { id ->
                    val saved = repository.getTodo(id)
                    if (saved != null) {
                        if (saved.isCompleted) reminderScheduler.cancel(id)
                        else if (scheduleReminder) reminderScheduler.schedule(saved)
                    }
                    messages.emit("已保存")
                    onSaved(id)
                }
                .onFailure { messages.emit(it.message ?: "保存失败") }
        }
    }

    fun complete(todoId: Long) {
        viewModelScope.launch {
            val next = repository.complete(todoId)
            reminderScheduler.cancel(todoId)
            next?.let(reminderScheduler::schedule)
            messages.emit("已移入已完成")
        }
    }

    fun deletePhysically(todoId: Long) {
        viewModelScope.launch {
            repository.deletePhysically(todoId)
            reminderScheduler.cancel(todoId)
            messages.emit("已删除")
        }
    }

    fun completeAll(todoIds: Collection<Long>) {
        viewModelScope.launch {
            val nextTodos = repository.completeAll(todoIds)
            todoIds.forEach(reminderScheduler::cancel)
            nextTodos.forEach(reminderScheduler::schedule)
            messages.emit("已批量完成 ${todoIds.size} 项")
        }
    }

    fun deleteAll(todoIds: Collection<Long>) {
        viewModelScope.launch {
            repository.deleteAll(todoIds)
            todoIds.forEach(reminderScheduler::cancel)
            messages.emit("已批量删除 ${todoIds.size} 项")
        }
    }

    fun saveNote(note: NoteEntity) {
        viewModelScope.launch {
            runCatching { repository.saveNote(note) }
                .onFailure { messages.emit(it.message ?: "保存笔记失败") }
        }
    }

    fun deleteNotes(noteIds: Collection<Long>) {
        if (noteIds.isEmpty()) return
        viewModelScope.launch {
            runCatching { repository.deleteNotes(noteIds) }
                .onSuccess { messages.emit("已删除 ${noteIds.size} 张纸") }
                .onFailure { messages.emit(it.message ?: "删除笔记失败") }
        }
    }

    suspend fun exportBackup(): String = repository.exportBackup()

    fun importBackupOverwrite(json: String) {
        viewModelScope.launch {
            runCatching { repository.importBackupOverwrite(json) }
                .onSuccess {
                    activeTodos.value.forEach { reminderScheduler.schedule(it) }
                    messages.emit("已覆盖导入备份")
                }
                .onFailure { messages.emit(it.message ?: "导入失败") }
        }
    }
}

class TodoViewModelFactory(
    private val repository: TodoRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return TodoViewModel(repository, reminderScheduler) as T
    }
}
