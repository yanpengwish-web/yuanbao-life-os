package com.yuanbao.life.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yuanbao.life.data.entity.LifeRecordEntity
import com.yuanbao.life.data.repository.LifeRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LifeViewModel(private val repository: LifeRepository) : ViewModel() {
    val records: StateFlow<List<LifeRecordEntity>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val messages = MutableSharedFlow<String>()

    fun save(record: LifeRecordEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.save(record) }
                .onSuccess {
                    messages.emit("已保存记录")
                    onSaved(it)
                }
                .onFailure { messages.emit(it.message ?: "保存失败") }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
            messages.emit("已删除记录")
        }
    }

    fun deleteAll(ids: Collection<Long>) {
        viewModelScope.launch {
            repository.deleteAll(ids)
            messages.emit("已批量删除 " + ids.size + " 条记录")
        }
    }

    suspend fun exportBackup(): String = repository.exportBackup()

    fun importBackupOverwrite(json: String) {
        viewModelScope.launch {
            runCatching { repository.importBackupOverwrite(json) }
                .onSuccess { messages.emit("已覆盖导入备份") }
                .onFailure { messages.emit(it.message ?: "导入失败") }
        }
    }
}

class LifeViewModelFactory(
    private val repository: LifeRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return LifeViewModel(repository) as T
    }
}
