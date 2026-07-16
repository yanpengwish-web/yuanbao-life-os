package com.yuanbao.life.ui.screen.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yuanbao.life.data.entity.LifeRecordEntity
import com.yuanbao.life.domain.model.HealthAction
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.util.date.editorDateText
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun RecordEditorScreen(
    category: LifeCategory,
    record: LifeRecordEntity?,
    onBack: () -> Unit,
    onSave: (LifeRecordEntity) -> Unit
) {
    val now = remember { LocalDateTime.now() }
    val initialTime = record?.occurredAt ?: now
    var occurredDate by remember(record?.id, category) { mutableStateOf(initialTime.toLocalDate()) }
    var hour by remember(record?.id, category) { mutableStateOf(initialTime.hour.toString().padStart(2, '0')) }
    var minute by remember(record?.id, category) { mutableStateOf(initialTime.minute.toString().padStart(2, '0')) }
    var title by remember(record?.id, category) { mutableStateOf(record?.title ?: defaultTitle(category)) }
    var details by remember(record?.id, category) { mutableStateOf(record?.details.orEmpty()) }
    var numericValue by remember(record?.id, category) { mutableStateOf(record?.numericValue?.toString().orEmpty()) }
    var healthAction by remember(record?.id, category) {
        mutableStateOf(record?.healthAction ?: HealthAction.INNER_DEWORMING)
    }
    var place by remember(record?.id, category) { mutableStateOf(record?.place.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    fun buildRecord(): LifeRecordEntity? {
        val parsedHour = hour.toIntOrNull()
        val parsedMinute = minute.toIntOrNull()
        if (
            parsedHour == null ||
            parsedMinute == null ||
            parsedHour !in 0..23 ||
            parsedMinute !in 0..59
        ) {
            error = "时间无效"
            return null
        }
        val parsedNumber = numericValue.trim().takeIf { it.isNotBlank() }?.toDoubleOrNull()
        val cleanTitle = when (category) {
            LifeCategory.WEIGHT -> "体重记录"
            LifeCategory.HEALTH -> title.trim().ifBlank { healthAction.label }
            LifeCategory.DIET -> title.trim()
            LifeCategory.FOOTPRINT -> place.trim().ifBlank { title.trim() }
            LifeCategory.EVENT -> title.trim()
        }
        if (cleanTitle.isBlank()) {
            error = when (category) {
                LifeCategory.DIET -> "请填写狗粮名称"
                LifeCategory.FOOTPRINT -> "请填写地点"
                else -> "名称不能为空"
            }
            return null
        }
        if (category == LifeCategory.WEIGHT && (parsedNumber == null || parsedNumber <= 0)) {
            error = "请填写正确的体重"
            return null
        }
        if (category == LifeCategory.DIET && numericValue.isNotBlank() && (parsedNumber == null || parsedNumber <= 0)) {
            error = "分量需要是大于 0 的数字"
            return null
        }
        return LifeRecordEntity(
            id = record?.id ?: 0,
            category = category,
            title = cleanTitle,
            details = details.trim().ifBlank { null },
            occurredAt = LocalDateTime.of(occurredDate, LocalTime.of(parsedHour, parsedMinute)),
            numericValue = when (category) {
                LifeCategory.WEIGHT, LifeCategory.DIET -> parsedNumber
                else -> null
            },
            numericUnit = when (category) {
                LifeCategory.WEIGHT -> "kg"
                LifeCategory.DIET -> if (parsedNumber == null) null else "g"
                else -> null
            },
            healthAction = if (category == LifeCategory.HEALTH) healthAction else null,
            mealType = null,
            place = if (category == LifeCategory.FOOTPRINT) place.trim().ifBlank { null } else null,
            createdAt = record?.createdAt ?: now,
            updatedAt = LocalDateTime.now()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            (if (record == null) "新增" else "编辑") + category.label,
            style = MaterialTheme.typography.headlineSmall
        )
        when (category) {
            LifeCategory.WEIGHT -> {
                OutlinedTextField(
                    value = numericValue,
                    onValueChange = { numericValue = it },
                    label = { Text("体重（kg）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                DetailsField(details, { details = it })
            }
            LifeCategory.HEALTH -> {
                Text("项目", style = MaterialTheme.typography.titleMedium)
                HealthAction.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { action ->
                            FilterChip(
                                selected = healthAction == action,
                                onClick = {
                                    val shouldFollowAction = title == healthAction.label
                                    healthAction = action
                                    if (shouldFollowAction) title = action.label
                                },
                                label = { Text(action.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("记录名称") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                DetailsField(details, { details = it })
            }
            LifeCategory.DIET -> {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("狗粮名称") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = numericValue,
                    onValueChange = { numericValue = it },
                    label = { Text("分量（g，可选）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                DetailsField(details, { details = it })
            }
            LifeCategory.FOOTPRINT -> {
                OutlinedTextField(
                    value = place,
                    onValueChange = { place = it },
                    label = { Text("地点") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                DetailsField(details, { details = it }, label = "经历")
            }
            LifeCategory.EVENT -> {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("事件名称") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                DetailsField(details, { details = it }, label = "记录")
            }
        }
        DatePickerField(
            label = "日期",
            date = occurredDate,
            onDateSelected = { occurredDate = it },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = hour,
                onValueChange = { hour = it.take(2) },
                label = { Text("时") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = minute,
                onValueChange = { minute = it.take(2) },
                label = { Text("分") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("取消") }
            Button(
                onClick = {
                    buildRecord()?.let(onSave)
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("保存")
            }
        }
    }
}

@Composable
private fun DetailsField(value: String, onValueChange: (String) -> Unit, label: String = "备注") {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        minLines = 3
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerField(
    label: String,
    date: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, modifier = modifier) {
        Text(label + "：" + date.editorDateText())
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.toUtcMillis())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onDateSelected(it.toLocalDateUtc()) }
                    open = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

private fun defaultTitle(category: LifeCategory): String {
    return when (category) {
        LifeCategory.WEIGHT -> "体重记录"
        LifeCategory.HEALTH -> HealthAction.INNER_DEWORMING.label
        LifeCategory.DIET -> ""
        LifeCategory.FOOTPRINT -> ""
        LifeCategory.EVENT -> ""
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
private fun Long.toLocalDateUtc(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
