package com.yuanbao.schedule.ui.component

import androidx.compose.ui.graphics.Color
import com.yuanbao.schedule.domain.model.TodoQuadrant

private val urgentColors = listOf(
    Color(0xFFFFF3F0),
    Color(0xFFFFE5DF),
    Color(0xFFFFCEC4)
)
private val importantColors = listOf(
    Color(0xFFFFF9E7),
    Color(0xFFFFF0C8),
    Color(0xFFFFE0A5)
)
private val slowColors = listOf(
    Color(0xFFF1FAEA),
    Color(0xFFE2F3D6),
    Color(0xFFC7E6B8)
)
private val lightColors = listOf(
    Color(0xFFEEF7FF),
    Color(0xFFDDEEFF),
    Color(0xFFC4E1F6)
)

fun todoColor(quadrant: TodoQuadrant, gradient: Int = 2): Color {
    val colors = when (quadrant) {
        TodoQuadrant.URGENT -> urgentColors
        TodoQuadrant.IMPORTANT -> importantColors
        TodoQuadrant.SLOW -> slowColors
        TodoQuadrant.LIGHT -> lightColors
    }
    return colors[gradient.coerceIn(1, 3) - 1]
}

fun alternatingTodoColor(quadrant: TodoQuadrant, position: Int): Color {
    return todoColor(quadrant, if (position % 2 == 0) 1 else 2)
}

@Deprecated("Task colors are now determined by quadrant and view.")
val TodoCardColors: List<Color> = TodoQuadrant.entries.map { todoColor(it, 2) }

@Deprecated("Task colors are now determined by quadrant and view.")
fun todoColor(index: Int): Color = todoColor(TodoQuadrant.entries[index.mod(TodoQuadrant.entries.size)], 2)
