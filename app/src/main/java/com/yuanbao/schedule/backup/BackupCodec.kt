package com.yuanbao.schedule.backup

import com.yuanbao.schedule.data.entity.NoteEntity
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.model.TodoQuadrant
import com.yuanbao.schedule.domain.model.TodoRepeatType
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime

data class BackupPayload(
    val todos: List<TodoEntity>,
    val notes: List<NoteEntity>
) {
    val note: NoteEntity?
        get() = notes.firstOrNull()
}

object BackupCodec {
    const val VERSION = 5

    fun encode(todos: List<TodoEntity>, exportedAt: LocalDateTime): String {
        return encode(todos, emptyList(), exportedAt)
    }

    fun encode(todos: List<TodoEntity>, note: NoteEntity?, exportedAt: LocalDateTime): String {
        return encode(todos, listOfNotNull(note), exportedAt)
    }

    fun encode(todos: List<TodoEntity>, notes: List<NoteEntity>, exportedAt: LocalDateTime): String {
        val root = JSONObject()
            .put("version", VERSION)
            .put("exportedAt", exportedAt.toString())
            .put("todos", JSONArray())
        val array = root.getJSONArray("todos")
        todos.forEach { todo -> array.put(todo.toJson()) }
        root.put("notes", JSONArray().apply { notes.forEach { put(it.toJson()) } })
        return root.toString(2)
    }

    fun decode(json: String): List<TodoEntity> = decodePayload(json).todos

    fun decodePayload(json: String): BackupPayload {
        val root = JSONObject(json)
        val version = root.optInt("version", 1)
        require(version in 1..VERSION) { "不支持的备份版本" }
        val todos = root.getJSONArray("todos")
        val decodedTodos = buildList {
            for (index in 0 until todos.length()) {
                add(todos.getJSONObject(index).toTodo(index))
            }
        }
        val decodedNotes = if (root.has("notes")) {
            val notes = root.getJSONArray("notes")
            buildList {
                for (index in 0 until notes.length()) add(notes.getJSONObject(index).toNote())
            }
        } else {
            listOfNotNull(root.optJSONObject("note")?.toNote())
        }
        return BackupPayload(todos = decodedTodos, notes = decodedNotes)
    }
}

private fun TodoEntity.toJson(): JSONObject {
    return JSONObject()
        .put("id", id)
        .put("title", title)
        .put("description", description)
        .put("quadrant", quadrant.name)
        .put("startDate", startDate.toString())
        .put("endDate", endDate.toString())
        .put("remindEnabled", remindEnabled)
        .put("remindAt", remindAt?.toString())
        .put("alarmReminderEnabled", alarmReminderEnabled)
        .put("isCompleted", isCompleted)
        .put("completedAt", completedAt?.toString())
        .put("createdAt", createdAt.toString())
        .put("updatedAt", updatedAt.toString())
        .put("colorIndex", colorIndex)
        .put("repeatType", repeatType.name)
        .put("repeatDays", repeatDays)
        .put("repeatDayOfMonth", repeatDayOfMonth)
        .put("repeatMonth", repeatMonth)
        .put("repeatMonthDay", repeatMonthDay)
        .put("rolloverDays", rolloverDays)
}

private fun JSONObject.toTodo(index: Int): TodoEntity {
    val startDate = LocalDate.parse(getString("startDate"))
    val repeatType = optNullableString("repeatType")
        ?.let { runCatching { TodoRepeatType.valueOf(it) }.getOrNull() }
        ?: TodoRepeatType.OFF
    return TodoEntity(
        id = optLong("id", 0L),
        title = getString("title"),
        description = optNullableString("description"),
        quadrant = TodoQuadrant.valueOf(getString("quadrant")),
        startDate = startDate,
        endDate = LocalDate.parse(getString("endDate")),
        remindEnabled = getBoolean("remindEnabled"),
        remindAt = optNullableString("remindAt")?.let(LocalDateTime::parse),
        alarmReminderEnabled = optBoolean("alarmReminderEnabled", false),
        isCompleted = getBoolean("isCompleted"),
        completedAt = optNullableString("completedAt")?.let(LocalDateTime::parse),
        createdAt = LocalDateTime.parse(getString("createdAt")),
        updatedAt = LocalDateTime.parse(getString("updatedAt")),
        colorIndex = optInt("colorIndex", index),
        repeatType = repeatType,
        repeatDays = optString("repeatDays", ""),
        repeatDayOfMonth = optNullableInt("repeatDayOfMonth"),
        repeatMonth = optNullableInt("repeatMonth"),
        repeatMonthDay = optNullableInt("repeatMonthDay"),
        rolloverDays = optInt("rolloverDays", 0)
    )
}

private fun NoteEntity.toJson(): JSONObject {
    return JSONObject()
        .put("id", id)
        .put("title", title)
        .put("category", category)
        .put("content", content)
        .put("backgroundArgb", backgroundArgb)
        .put("imageUri", imageUri)
        .put("imagesJson", imagesJson)
        .put("drawingJson", drawingJson)
        .put("textStyleJson", textStyleJson)
        .put("floatingTextJson", floatingTextJson)
        .put("createdAt", createdAt.toString())
        .put("updatedAt", updatedAt.toString())
}

private fun JSONObject.toNote(): NoteEntity {
    return NoteEntity(
        id = optLong("id", NoteEntity.SINGLE_NOTE_ID),
        title = optString("title", ""),
        category = optString("category", "SQUARE"),
        content = optString("content", ""),
        backgroundArgb = optInt("backgroundArgb", 0xFFFFFBFE.toInt()),
        imageUri = optNullableString("imageUri"),
        imagesJson = optString("imagesJson", "[]"),
        drawingJson = optString("drawingJson", "[]"),
        textStyleJson = optString("textStyleJson", "{}"),
        floatingTextJson = optString("floatingTextJson", "[]"),
        createdAt = optNullableString("createdAt")?.let(LocalDateTime::parse)
            ?: optNullableString("updatedAt")?.let(LocalDateTime::parse)
            ?: LocalDateTime.now(),
        updatedAt = optNullableString("updatedAt")?.let(LocalDateTime::parse) ?: LocalDateTime.now()
    )
}

private fun JSONObject.optNullableString(name: String): String? {
    return if (!has(name) || isNull(name)) null else getString(name)
}

private fun JSONObject.optNullableInt(name: String): Int? {
    return if (!has(name) || isNull(name)) null else getInt(name)
}
