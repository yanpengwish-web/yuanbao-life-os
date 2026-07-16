package com.yuanbao.schedule.ui.pomodoro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

private data class DurationOption(val minutes: Int?, val label: String)

private val durationOptions = listOf(
    DurationOption(10, "10分钟"),
    DurationOption(20, "20分钟"),
    DurationOption(30, "30分钟"),
    DurationOption(50, "50分钟"),
    DurationOption(60, "1小时"),
    DurationOption(90, "1.5小时"),
    DurationOption(120, "2小时"),
    DurationOption(180, "3小时"),
    DurationOption(null, "自定义")
)

@Composable
fun PomodoroSetupDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selectedMinutes by remember { mutableIntStateOf(30) }
    var custom by remember { mutableStateOf(false) }
    var hoursText by remember { mutableStateOf("") }
    var minutesText by remember { mutableStateOf("") }
    val customMinutes = (hoursText.toIntOrNull() ?: 0) * 60 + (minutesText.toIntOrNull() ?: 0)
    val finalMinutes = if (custom) customMinutes else selectedMinutes

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("专注时间") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                durationOptions.chunked(3).forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowOptions.forEach { option ->
                            FilterChip(
                                selected = if (option.minutes == null) custom
                                else !custom && selectedMinutes == option.minutes,
                                onClick = {
                                    if (option.minutes == null) {
                                        custom = true
                                    } else {
                                        selectedMinutes = option.minutes
                                        custom = false
                                    }
                                },
                                label = { Text(option.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (custom) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = hoursText,
                            onValueChange = { hoursText = it.filter(Char::isDigit).take(2) },
                            label = { Text("小时") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(104.dp),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = minutesText,
                            onValueChange = { minutesText = it.filter(Char::isDigit).take(2) },
                            label = { Text("分钟") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(104.dp),
                            singleLine = true
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = finalMinutes in 1..1_440,
                onClick = { onConfirm(finalMinutes) }
            ) { Text("确认") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
