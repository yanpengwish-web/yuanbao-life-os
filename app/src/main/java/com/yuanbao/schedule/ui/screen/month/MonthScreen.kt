package com.yuanbao.schedule.ui.screen.month

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanbao.schedule.calendar.CalendarEvent
import com.yuanbao.schedule.calendar.todoDisplayTitle
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.model.TodoQuadrant
import com.yuanbao.schedule.domain.usecase.DateRangeFilter
import com.yuanbao.schedule.ui.component.todoColor
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun MonthScreen(
    activeTodos: List<TodoEntity>,
    calendarEvents: List<CalendarEvent>,
    onEdit: (Long) -> Unit,
    onComplete: (Long) -> Unit
) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var expandedDate by remember { mutableStateOf<LocalDate?>(null) }
    val weeks = remember(month) { monthGrid(month).chunked(7) }

    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { month = month.minusMonths(1) }) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = "上个月")
            }
            Text(
                month.year.toString() + "年" + month.monthValue + "月",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = { month = month.plusMonths(1) }) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "下个月")
            }
        }
        WeekdayHeader()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(weeks, key = { week -> week.firstOrNull { it != null }?.toString() ?: "empty" }) { week ->
                MonthWeekRow(
                    week = week,
                    activeTodos = activeTodos,
                    calendarEvents = calendarEvents,
                    onExpand = { expandedDate = it },
                    onEdit = onEdit,
                    onComplete = onComplete
                )
            }
        }
    }

    expandedDate?.let { date ->
        val todos = activeTodos.filter { DateRangeFilter.isVisibleOn(it, date) }
        val events = calendarEvents.filter { it.occursOn(date) }
        AlertDialog(
            onDismissRequest = { expandedDate = null },
            confirmButton = { TextButton(onClick = { expandedDate = null }) { Text("关闭") } },
            title = { Text(date.monthValue.toString() + "月" + date.dayOfMonth + "日") },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(todos, key = { "todo-${it.id}" }) { todo ->
                        ExpandedTodoTag(
                            todo = todo,
                            onEdit = { onEdit(todo.id) },
                            onComplete = { onComplete(todo.id) }
                        )
                    }
                    items(events, key = { "calendar-${it.id}-${it.begin}" }) { event ->
                        ExpandedCalendarTag(event)
                    }
                    if (todos.isEmpty() && events.isEmpty()) {
                        item { Text("暂无安排", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        )
    }
}

@Composable
private fun WeekdayHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
    ) {
        listOf("一", "二", "三", "四", "五", "六", "日").forEach { day ->
            Text(
                text = day,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 3.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleSmall,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MonthWeekRow(
    week: List<LocalDate?>,
    activeTodos: List<TodoEntity>,
    calendarEvents: List<CalendarEvent>,
    onExpand: (LocalDate) -> Unit,
    onEdit: (Long) -> Unit,
    onComplete: (Long) -> Unit
) {
    val segments = remember(week, activeTodos, calendarEvents) {
        buildList {
            activeTodos.forEach { todo ->
                val indexes = week.indices.filter { index ->
                    week[index]?.let { DateRangeFilter.isVisibleOn(todo, it) } == true
                }
                if (indexes.isNotEmpty()) {
                    add(
                        MonthSegment(
                            key = "todo-${todo.id}",
                            title = todo.title,
                            quadrant = todo.quadrant,
                            startIndex = indexes.first(),
                            endIndex = indexes.last(),
                            todo = todo
                        )
                    )
                }
            }
            calendarEvents.forEach { event ->
                val indexes = week.indices.filter { index -> week[index]?.let(event::occursOn) == true }
                if (indexes.isNotEmpty()) {
                    add(
                        MonthSegment(
                            key = "calendar-${event.id}-${event.begin}",
                            title = event.todoDisplayTitle(),
                            quadrant = TodoQuadrant.URGENT,
                            startIndex = indexes.first(),
                            endIndex = indexes.last(),
                            calendarEvent = event
                        )
                    )
                }
            }
        }
    }
    val placement = remember(segments) { placeSegments(segments) }
    val allCounts = IntArray(7)
    val shownCounts = IntArray(7)
    segments.forEach { segment ->
        for (index in segment.startIndex..segment.endIndex) allCounts[index]++
    }
    placement.forEach { placed ->
        for (index in placed.segment.startIndex..placed.segment.endIndex) shownCounts[index]++
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        val cellWidth = maxWidth / 7
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(25.dp)
        ) {
            week.forEach { date ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    if (date != null) {
                        Text(
                            text = date.dayOfMonth.toString(),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .combinedClickable(onClick = { onExpand(date) })
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
        placement.forEach { placed ->
            val segment = placed.segment
            val firstDate = week[segment.startIndex] ?: return@forEach
            MonthTodoTag(
                segment = segment,
                visibleColumns = segment.endIndex - segment.startIndex + 1,
                modifier = Modifier
                    .offset(
                        x = cellWidth * segment.startIndex.toFloat() + 1.dp,
                        y = 27.dp + 24.dp * placed.lane.toFloat()
                    )
                    .width(cellWidth * (segment.endIndex - segment.startIndex + 1).toFloat() - 2.dp)
                    .height(21.dp),
                onOpenCalendar = { onExpand(firstDate) },
                onEdit = { segment.todo?.let { onEdit(it.id) } },
                onComplete = { segment.todo?.let { onComplete(it.id) } }
            )
        }
        week.forEachIndexed { index, date ->
            val hidden = (allCounts[index] - shownCounts[index]).coerceAtLeast(0)
            if (date != null && hidden > 0) {
                Text(
                    text = "+$hidden",
                    modifier = Modifier
                        .offset(x = cellWidth * index.toFloat(), y = 77.dp)
                        .width(cellWidth)
                        .combinedClickable(onClick = { onExpand(date) }),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private data class MonthSegment(
    val key: String,
    val title: String,
    val quadrant: TodoQuadrant,
    val startIndex: Int,
    val endIndex: Int,
    val todo: TodoEntity? = null,
    val calendarEvent: CalendarEvent? = null
)

private data class PlacedMonthSegment(val segment: MonthSegment, val lane: Int)

private fun placeSegments(segments: List<MonthSegment>): List<PlacedMonthSegment> {
    val laneEnds = intArrayOf(-1, -1)
    return segments
        .sortedWith(
            compareBy<MonthSegment> { it.startIndex }
                .thenBy { if (it.quadrant == TodoQuadrant.URGENT) 0 else 1 }
                .thenByDescending { it.endIndex - it.startIndex }
        )
        .mapNotNull { segment ->
            val lane = laneEnds.indices.firstOrNull { laneEnds[it] < segment.startIndex } ?: return@mapNotNull null
            laneEnds[lane] = segment.endIndex
            PlacedMonthSegment(segment, lane)
        }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MonthTodoTag(
    segment: MonthSegment,
    visibleColumns: Int,
    modifier: Modifier,
    onOpenCalendar: () -> Unit,
    onEdit: () -> Unit,
    onComplete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val visibleTitle = segment.title.take((visibleColumns * 4).coerceAtLeast(4))
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .combinedClickable(
                onClick = { if (segment.todo == null) onOpenCalendar() else onEdit() },
                onLongClick = { if (segment.todo == null) onOpenCalendar() else menuOpen = true }
            ),
        color = todoColor(segment.quadrant, 2),
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Box(Modifier.fillMaxSize()) {
            Text(
                text = visibleTitle,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 1.dp),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
            if (segment.todo != null) {
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("修改") }, onClick = { menuOpen = false; onEdit() })
                    DropdownMenuItem(text = { Text("完成") }, onClick = { menuOpen = false; onComplete() })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpandedTodoTag(todo: TodoEntity, onEdit: () -> Unit, onComplete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onEdit, onLongClick = { menuOpen = true }),
        color = todoColor(todo.quadrant, 2),
        shape = MaterialTheme.shapes.small
    ) {
        Box(Modifier.fillMaxWidth()) {
            Text(
                todo.title,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text("修改") }, onClick = { menuOpen = false; onEdit() })
                DropdownMenuItem(text = { Text("完成") }, onClick = { menuOpen = false; onComplete() })
            }
        }
    }
}

@Composable
private fun ExpandedCalendarTag(event: CalendarEvent) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = todoColor(TodoQuadrant.URGENT, 2),
        shape = MaterialTheme.shapes.small
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = event.todoDisplayTitle(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Clip
            )
            Text(
                text = "急 · 本地日历",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun monthGrid(month: YearMonth): List<LocalDate?> {
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value - 1
    val days = (1..month.lengthOfMonth()).map(month::atDay)
    val total = leading + days.size
    val trailing = (7 - total % 7).let { if (it == 7) 0 else it }
    return List(leading) { null } + days + List(trailing) { null }
}
