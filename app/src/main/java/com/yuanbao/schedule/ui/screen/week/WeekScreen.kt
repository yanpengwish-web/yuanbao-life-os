package com.yuanbao.schedule.ui.screen.week

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.usecase.DateRangeFilter
import com.yuanbao.schedule.ui.component.todoColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Composable
fun WeekScreen(
    activeTodos: List<TodoEntity>,
    onEdit: (Long) -> Unit,
    onComplete: (Long) -> Unit
) {
    var weekStart by remember {
        mutableStateOf(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))
    }
    val weekEnd = weekStart.plusDays(6)
    val longTodos = activeTodos.filter { todo ->
        todo.endDate.isAfter(todo.startDate) &&
            (0..6).any { offset -> DateRangeFilter.isVisibleOn(todo, weekStart.plusDays(offset.toLong())) }
    }
    val regions = buildList {
        add(WeekRegion("长待办", longTodos))
        listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { index, label ->
            val date = weekStart.plusDays(index.toLong())
            add(
                WeekRegion(
                    title = "周" + label + " " + date.monthValue + "/" + date.dayOfMonth,
                    todos = activeTodos.filter { todo ->
                        !todo.endDate.isAfter(todo.startDate) && DateRangeFilter.isVisibleOn(todo, date)
                    }
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { weekStart = weekStart.minusWeeks(1) }) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = "上一周")
            }
            Text(
                weekStart.monthValue.toString() + "月" + weekStart.dayOfMonth + "日 - " +
                    weekEnd.monthValue + "月" + weekEnd.dayOfMonth + "日",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = { weekStart = weekStart.plusWeeks(1) }) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "下一周")
            }
        }
        repeat(4) { row ->
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeekRegionCard(
                    region = regions[row * 2],
                    onEdit = onEdit,
                    onComplete = onComplete,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                WeekRegionCard(
                    region = regions[row * 2 + 1],
                    onEdit = onEdit,
                    onComplete = onComplete,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

private data class WeekRegion(
    val title: String,
    val todos: List<TodoEntity>
)

@Composable
private fun WeekRegionCard(
    region: WeekRegion,
    onEdit: (Long) -> Unit,
    onComplete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.small
    ) {
        Column(Modifier.fillMaxSize()) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)) {
                Text(
                    text = region.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
            if (region.todos.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("暂无", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            } else {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val itemHeight = ((maxHeight - 11.dp) / 4).coerceAtLeast(20.dp)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            start = 5.dp,
                            top = 4.dp,
                            end = 5.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(region.todos, key = { it.id }) { todo ->
                            WeekTodoTag(
                                todo = todo,
                                itemHeight = itemHeight,
                                onEdit = { onEdit(todo.id) },
                                onComplete = { onComplete(todo.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeekTodoTag(
    todo: TodoEntity,
    itemHeight: androidx.compose.ui.unit.Dp,
    onEdit: () -> Unit,
    onComplete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(itemHeight)
            .combinedClickable(onClick = onEdit, onLongClick = onComplete),
        color = todoColor(todo.quadrant, 2),
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = todo.title,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                fontSize = 12.sp,
                lineHeight = 14.sp
            )
            if (todo.remindEnabled) {
                Icon(
                    Icons.Outlined.Alarm,
                    contentDescription = "已设置提醒",
                    modifier = Modifier.height(14.dp)
                )
            }
        }
    }
}
