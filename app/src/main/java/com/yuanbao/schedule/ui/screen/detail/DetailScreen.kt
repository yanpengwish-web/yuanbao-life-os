package com.yuanbao.schedule.ui.screen.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.model.TodoQuadrant
import com.yuanbao.schedule.domain.model.TodoRepeatType
import com.yuanbao.schedule.domain.usecase.asRepeatDays
import com.yuanbao.schedule.domain.usecase.repeatWeekdaySet
import com.yuanbao.schedule.domain.usecase.TodoDateSelection
import com.yuanbao.schedule.domain.usecase.TodoDateSelectionState
import com.yuanbao.schedule.util.date.fullText
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.YearMonth
import java.time.ZoneOffset

@Composable
fun DetailScreen(
    todo: TodoEntity?,
    onBack: () -> Unit,
    onSave: (TodoEntity, Boolean) -> Unit
) {
    val now = remember { LocalDateTime.now() }
    val today = remember { LocalDate.now() }
    var title by remember(todo?.id) { mutableStateOf(todo?.title.orEmpty()) }
    var description by remember(todo?.id) { mutableStateOf(todo?.description.orEmpty()) }
    var quadrant by remember(todo?.id) { mutableStateOf(todo?.quadrant ?: TodoQuadrant.IMPORTANT) }
    var startDate by remember(todo?.id) { mutableStateOf(todo?.startDate ?: today) }
    var endDate by remember(todo?.id) { mutableStateOf(todo?.endDate ?: today) }
    var remindEnabled by remember(todo?.id) { mutableStateOf(todo?.remindEnabled ?: false) }
    var alarmReminderEnabled by remember(todo?.id) { mutableStateOf(todo?.alarmReminderEnabled ?: false) }
    var remindDate by remember(todo?.id) { mutableStateOf(todo?.remindAt?.toLocalDate() ?: startDate) }
    var remindHour by remember(todo?.id) { mutableStateOf((todo?.remindAt?.hour ?: 9).toString().padStart(2, '0')) }
    var remindMinute by remember(todo?.id) { mutableStateOf((todo?.remindAt?.minute ?: 0).toString().padStart(2, '0')) }
    var isCompleted by remember(todo?.id) { mutableStateOf(todo?.isCompleted ?: false) }
    var repeatType by remember(todo?.id) { mutableStateOf(todo?.repeatType ?: TodoRepeatType.OFF) }
    var repeatWeekdays by remember(todo?.id) { mutableStateOf(todo?.repeatWeekdaySet().orEmpty()) }
    var repeatDayOfMonth by remember(todo?.id) {
        mutableStateOf((todo?.repeatDayOfMonth ?: startDate.dayOfMonth).toString())
    }
    var repeatMonth by remember(todo?.id) {
        mutableStateOf((todo?.repeatMonth ?: startDate.monthValue).toString())
    }
    var repeatMonthDay by remember(todo?.id) {
        mutableStateOf((todo?.repeatMonthDay ?: startDate.dayOfMonth).toString())
    }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingPastReminder by remember { mutableStateOf<TodoEntity?>(null) }
    val repeating = repeatType != TodoRepeatType.OFF

    fun buildTodo(): TodoEntity? {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            error = "名称不能为空"
            return null
        }
        if (endDate.isBefore(startDate)) {
            error = "结束日期必须晚于开始日期"
            return null
        }
        if (repeating && startDate != endDate) {
            error = "循环待办仅支持单日日期"
            return null
        }
        val hour = remindHour.toIntOrNull()
        val minute = remindMinute.toIntOrNull()
        if (remindEnabled && (hour == null || minute == null || hour !in 0..23 || minute !in 0..59)) {
            error = "提醒时间无效"
            return null
        }

        val monthlyDay = repeatDayOfMonth.toIntOrNull()
        val yearlyMonth = repeatMonth.toIntOrNull()
        val yearlyDay = repeatMonthDay.toIntOrNull()
        when (repeatType) {
            TodoRepeatType.WEEKLY -> if (repeatWeekdays.isEmpty()) {
                error = "请至少选择一个星期"
                return null
            }
            TodoRepeatType.MONTHLY -> if (monthlyDay == null || monthlyDay !in 1..31) {
                error = "每月日期应为 1 到 31"
                return null
            }
            TodoRepeatType.YEARLY -> {
                val valid = yearlyMonth != null && yearlyDay != null &&
                    yearlyMonth in 1..12 && yearlyDay in 1..Month.of(yearlyMonth).maxLength()
                if (!valid) {
                    error = "每年日期无效"
                    return null
                }
            }
            else -> Unit
        }

        val remindAt = if (remindEnabled) {
            LocalDateTime.of(remindDate, LocalTime.of(hour!!, minute!!))
        } else {
            null
        }
        val completedAt = when {
            !isCompleted -> null
            todo?.isCompleted == true -> todo.completedAt ?: now
            else -> LocalDateTime.now()
        }
        val datesUnchanged = todo != null && todo.startDate == startDate && todo.endDate == endDate
        return TodoEntity(
            id = todo?.id ?: 0,
            title = cleanTitle,
            description = description.trim().ifBlank { null },
            quadrant = quadrant,
            startDate = startDate,
            endDate = endDate,
            remindEnabled = remindEnabled,
            remindAt = remindAt,
            alarmReminderEnabled = remindEnabled && alarmReminderEnabled,
            isCompleted = isCompleted,
            completedAt = completedAt,
            createdAt = todo?.createdAt ?: now,
            updatedAt = LocalDateTime.now(),
            colorIndex = todo?.colorIndex ?: 0,
            repeatType = repeatType,
            repeatDays = if (repeatType == TodoRepeatType.WEEKLY) repeatWeekdays.asRepeatDays() else "",
            repeatDayOfMonth = if (repeatType == TodoRepeatType.MONTHLY) monthlyDay else null,
            repeatMonth = if (repeatType == TodoRepeatType.YEARLY) yearlyMonth else null,
            repeatMonthDay = if (repeatType == TodoRepeatType.YEARLY) yearlyDay else null,
            rolloverDays = if (datesUnchanged) todo?.rolloverDays ?: 0 else 0
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(if (todo == null) "新建待办" else "编辑待办", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("名称") },
            singleLine = true
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("描述/备注") },
            minLines = 3
        )
        Text("程度", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TodoQuadrant.entries.forEach { option ->
                FilterChip(
                    selected = quadrant == option,
                    onClick = { quadrant = option },
                    label = { Text(option.label) }
                )
            }
        }
        DateRangeField(
            startDate = startDate,
            endDate = endDate,
            singleDayOnly = repeating,
            onRangeSelected = { start, end ->
                startDate = start
                endDate = if (repeating) start else end
                if (remindDate.isBefore(start)) remindDate = start
            },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text("循环", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(
                checked = repeating,
                onCheckedChange = { enabled ->
                    repeatType = if (enabled) TodoRepeatType.DAILY else TodoRepeatType.OFF
                    if (enabled) endDate = startDate
                }
            )
        }
        if (repeating) {
            RepeatSettings(
                repeatType = repeatType,
                onRepeatTypeChange = {
                    repeatType = it
                    endDate = startDate
                    if (it == TodoRepeatType.WEEKLY && repeatWeekdays.isEmpty()) {
                        repeatWeekdays = setOf(startDate.dayOfWeek.value)
                    }
                },
                selectedWeekdays = repeatWeekdays,
                onWeekdaysChange = { repeatWeekdays = it },
                monthDay = repeatDayOfMonth,
                onMonthDayChange = { repeatDayOfMonth = it },
                yearMonth = repeatMonth,
                onYearMonthChange = { repeatMonth = it },
                yearDay = repeatMonthDay,
                onYearDayChange = { repeatMonthDay = it }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text("提醒", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(
                checked = remindEnabled,
                onCheckedChange = {
                    remindEnabled = it
                    if (!it) alarmReminderEnabled = false
                }
            )
        }
        if (remindEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("闹铃提醒", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = alarmReminderEnabled, onCheckedChange = { alarmReminderEnabled = it })
            }
            DatePickerField("提醒日期", remindDate, onDateSelected = { remindDate = it }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = remindHour,
                    onValueChange = { remindHour = it.filter(Char::isDigit).take(2) },
                    label = { Text("时") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = remindMinute,
                    onValueChange = { remindMinute = it.filter(Char::isDigit).take(2) },
                    label = { Text("分") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
        }
        if (todo != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text("已完成", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(checked = isCompleted, onCheckedChange = { isCompleted = it })
            }
        }
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("取消") }
            Button(
                onClick = {
                    val built = buildTodo() ?: return@Button
                    if (
                        built.remindEnabled && built.repeatType == TodoRepeatType.OFF &&
                        built.remindAt != null && built.remindAt.isBefore(LocalDateTime.now())
                    ) {
                        pendingPastReminder = built
                    } else {
                        onSave(built, true)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("保存")
            }
        }
    }

    pendingPastReminder?.let { built ->
        AlertDialog(
            onDismissRequest = { pendingPastReminder = null },
            title = { Text("提醒时间已过") },
            text = { Text("可以保存待办，但不会安排过去的通知或闹铃。") },
            confirmButton = {
                TextButton(onClick = {
                    pendingPastReminder = null
                    onSave(built, false)
                }) { Text("仍然保存") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPastReminder = null }) { Text("返回修改") }
            }
        )
    }
}

@Composable
private fun RepeatSettings(
    repeatType: TodoRepeatType,
    onRepeatTypeChange: (TodoRepeatType) -> Unit,
    selectedWeekdays: Set<Int>,
    onWeekdaysChange: (Set<Int>) -> Unit,
    monthDay: String,
    onMonthDayChange: (String) -> Unit,
    yearMonth: String,
    onYearMonthChange: (String) -> Unit,
    yearDay: String,
    onYearDayChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 150.dp, max = 220.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LazyColumn(
            modifier = Modifier.weight(0.4f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(TodoRepeatType.entries.filter { it != TodoRepeatType.OFF }, key = { it.name }) { option ->
                FilterChip(
                    selected = repeatType == option,
                    onClick = { onRepeatTypeChange(option) },
                    label = { Text(option.label) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Surface(
            modifier = Modifier
                .weight(0.6f)
                .fillMaxSize(),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ) {
            when (repeatType) {
                TodoRepeatType.WEEKLY -> WeekdaySelector(selectedWeekdays, onWeekdaysChange)
                TodoRepeatType.MONTHLY -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CompactNumberSetting("每月", "日", monthDay, 1..31, onMonthDayChange)
                }
                TodoRepeatType.YEARLY -> Column(
                    modifier = Modifier.fillMaxSize().padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CompactNumberSetting("月份", "月", yearMonth, 1..12, onYearMonthChange)
                    CompactNumberSetting("日期", "日", yearDay, 1..31, onYearDayChange)
                }
                else -> Spacer(Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun WeekdaySelector(selected: Set<Int>, onChange: (Set<Int>) -> Unit) {
    val days = listOf(1 to "一", 2 to "二", 3 to "三", 4 to "四", 5 to "五", 6 to "六", 7 to "日")
    Column(
        modifier = Modifier.padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        days.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { (value, label) ->
                    FilterChip(
                        selected = value in selected,
                        onClick = { onChange(if (value in selected) selected - value else selected + value) },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CompactNumberSetting(
    prefix: String,
    suffix: String,
    value: String,
    range: IntRange,
    onValueChange: (String) -> Unit
) {
    val number = value.toIntOrNull() ?: range.first
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(prefix, style = MaterialTheme.typography.labelMedium)
        IconButton(
            onClick = { onValueChange((number - 1).coerceIn(range).toString()) },
            modifier = Modifier.size(34.dp)
        ) {
            Icon(Icons.Outlined.Remove, contentDescription = "减少", modifier = Modifier.size(18.dp))
        }
        Surface(
            modifier = Modifier
                .width(44.dp)
                .height(38.dp),
            shape = MaterialTheme.shapes.extraSmall,
            color = MaterialTheme.colorScheme.surface
        ) {
            Box(contentAlignment = Alignment.Center) {
                BasicTextField(
                    value = value,
                    onValueChange = { onValueChange(it.filter(Char::isDigit).take(2)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
                    modifier = Modifier.width(38.dp)
                )
            }
        }
        IconButton(
            onClick = { onValueChange((number + 1).coerceIn(range).toString()) },
            modifier = Modifier.size(34.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "增加", modifier = Modifier.size(18.dp))
        }
        Text(suffix, style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRangeField(
    startDate: LocalDate,
    endDate: LocalDate,
    singleDayOnly: Boolean,
    onRangeSelected: (LocalDate, LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val entryText = if (startDate == endDate) {
        "日期  ${startDate.fullText()}"
    } else {
        "日期  ${startDate.year}/${startDate.monthValue}/${startDate.dayOfMonth} - " +
            "${endDate.year}/${endDate.monthValue}/${endDate.dayOfMonth}"
    }
    OutlinedButton(onClick = { open = true }, modifier = modifier) {
        Text(entryText, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
    }
    if (open) {
        TodoDatePickerDialog(
            initialStart = startDate,
            initialEnd = endDate,
            singleDayOnly = singleDayOnly,
            onDismiss = { open = false },
            onConfirm = { start, end ->
                onRangeSelected(start, end)
                open = false
            }
        )
    }
}

@Composable
private fun TodoDatePickerDialog(
    initialStart: LocalDate,
    initialEnd: LocalDate,
    singleDayOnly: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate) -> Unit
) {
    var visibleMonth by remember(initialStart) { mutableStateOf(YearMonth.from(initialStart)) }
    var draftStart by remember(initialStart, initialEnd) { mutableStateOf(initialStart) }
    var draftEnd by remember(initialStart, initialEnd) { mutableStateOf(initialEnd) }
    var clickCount by remember(initialStart, initialEnd) { mutableIntStateOf(0) }
    val cells = remember(visibleMonth) { datePickerCells(visibleMonth) }

    fun select(date: LocalDate) {
        val next = TodoDateSelection.select(
            current = TodoDateSelectionState(draftStart, draftEnd, clickCount),
            clicked = date,
            singleDayOnly = singleDayOnly
        )
        draftStart = next.start
        draftEnd = next.end
        clickCount = next.clickCount
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("选择日期", style = MaterialTheme.typography.titleLarge)
                if (draftStart == draftEnd) {
                    Text(draftStart.fullText(), style = MaterialTheme.typography.bodyLarge)
                } else {
                    Text("开始  ${draftStart.fullText()}", style = MaterialTheme.typography.bodyMedium)
                    Text("结束  ${draftEnd.fullText()}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { visibleMonth = visibleMonth.minusMonths(1) }) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "上个月")
                    }
                    Text(
                        "${visibleMonth.year}年${visibleMonth.monthValue}月",
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = { visibleMonth = visibleMonth.plusMonths(1) }) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "下个月")
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { date ->
                            DatePickerDay(
                                date = date,
                                start = draftStart,
                                end = draftEnd,
                                onClick = ::select,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(draftStart, if (singleDayOnly) draftStart else draftEnd) }) {
                Text("确定")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun DatePickerDay(
    date: LocalDate?,
    start: LocalDate,
    end: LocalDate,
    onClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.height(40.dp), contentAlignment = Alignment.Center) {
        if (date == null) return@Box
        val isBoundary = date == start || date == end
        val inRange = !date.isBefore(start) && !date.isAfter(end)
        val isToday = date == LocalDate.now()
        Box(
            modifier = Modifier
                .size(34.dp)
                .then(
                    when {
                        isBoundary -> Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
                        inRange -> Modifier.background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(6.dp))
                        else -> Modifier
                    }
                )
                .then(
                    if (isToday && !isBoundary) Modifier.border(
                        1.dp,
                        MaterialTheme.colorScheme.primary,
                        CircleShape
                    ) else Modifier
                )
                .clickable { onClick(date) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                color = if (isBoundary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

private fun datePickerCells(month: YearMonth): List<LocalDate?> {
    val leading = month.atDay(1).dayOfWeek.value - 1
    val dates = (1..month.lengthOfMonth()).map(month::atDay)
    return (List(leading) { null } + dates).let { values ->
        values + List(42 - values.size) { null }
    }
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
        Text("$label：${date.fullText()}")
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
            dismissButton = { TextButton(onClick = { open = false }) { Text("取消") } }
        ) {
            DatePicker(state = state)
        }
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
private fun Long.toLocalDateUtc(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
