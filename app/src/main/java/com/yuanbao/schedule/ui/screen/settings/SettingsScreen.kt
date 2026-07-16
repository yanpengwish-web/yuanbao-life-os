package com.yuanbao.schedule.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yuanbao.schedule.settings.MainTab
import com.yuanbao.schedule.settings.PomodoroStyle
import com.yuanbao.schedule.settings.PomodoroColor
import com.yuanbao.schedule.settings.ScheduleSettings

@Composable
fun SettingsScreen(
    settings: ScheduleSettings,
    onTabVisibilityChange: (MainTab, Boolean) -> Unit,
    onCalendarEnabledChange: (Boolean) -> Unit,
    onPomodoroStyleChange: (PomodoroStyle) -> Unit,
    onPomodoroRingColorChange: (PomodoroColor) -> Unit,
    onPomodoroContentColorChange: (PomodoroColor) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)
    ) {
        item {
            SectionTitle("底部主界面")
        }
        items(MainTab.entries, key = { it.name }) { tab ->
            SettingSwitchRow(
                label = tab.label,
                checked = settings.isVisible(tab),
                enabled = !settings.isVisible(tab) || settings.visibleTabs.size > 1,
                onCheckedChange = { onTabVisibilityChange(tab, it) }
            )
        }
        item { HorizontalDivider(Modifier.padding(vertical = 10.dp)) }
        item { SectionTitle("本地日历") }
        item {
            SettingSwitchRow(
                label = "读取日程、生日、纪念日和倒数日",
                checked = settings.readLocalCalendar,
                onCheckedChange = onCalendarEnabledChange
            )
        }
        item { HorizontalDivider(Modifier.padding(vertical = 10.dp)) }
        item { SectionTitle("番茄钟样式") }
        items(PomodoroStyle.entries, key = { it.name }) { style ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RadioButton(
                    selected = settings.pomodoroStyle == style,
                    onClick = { onPomodoroStyleChange(style) }
                )
                Text(style.label, style = MaterialTheme.typography.bodyLarge)
            }
        }
        item {
            ColorSettingRow(
                title = "圆圈颜色",
                selected = settings.pomodoroRingColor,
                onSelected = onPomodoroRingColorChange
            )
        }
        item {
            ColorSettingRow(
                title = "字体与按钮颜色",
                selected = settings.pomodoroContentColor,
                onSelected = onPomodoroContentColorChange
            )
        }
    }
}

@Composable
private fun ColorSettingRow(
    title: String,
    selected: PomodoroColor,
    onSelected: (PomodoroColor) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    ) {
        Text(
            text = "$title · ${selected.label}",
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodyLarge
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(PomodoroColor.entries.size) { index ->
                val option = PomodoroColor.entries[index]
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(34.dp)
                        .semantics { contentDescription = "$title：${option.label}" }
                        .background(Color(option.argb), CircleShape)
                        .border(
                            width = if (selected == option) 3.dp else 1.dp,
                            color = if (selected == option) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                        .clickable { onSelected(option) }
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
