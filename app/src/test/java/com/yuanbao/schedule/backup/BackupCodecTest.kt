package com.yuanbao.schedule.backup

import com.yuanbao.schedule.testTodo
import com.yuanbao.schedule.data.entity.NoteEntity
import com.yuanbao.schedule.domain.model.TodoRepeatType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDateTime

class BackupCodecTest {
    @Test
    fun backupRoundTripKeepsTodoFields() {
        val exportedAt = LocalDateTime.of(2026, 7, 9, 9, 0)
        val todos = listOf(testTodo(id = 7, title = "备份测试", remindEnabled = true, remindAt = exportedAt.plusHours(2)))
        val json = BackupCodec.encode(todos, exportedAt)
        val decoded = BackupCodec.decode(json)
        assertEquals(todos, decoded)
    }

    @Test
    fun unsupportedVersionFailsFast() {
        val json = """{"version":99,"exportedAt":"2026-07-09T09:00","todos":[]}"""
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(json)
        }
    }

    @Test
    fun versionTwoBackupUsesSafeDefaultsForNewFields() {
        val json = """
            {
              "version": 2,
              "todos": [{
                "id": 3,
                "title": "旧备份",
                "quadrant": "IMPORTANT",
                "startDate": "2026-07-09",
                "endDate": "2026-07-09",
                "remindEnabled": false,
                "isCompleted": false,
                "createdAt": "2026-07-09T08:00",
                "updatedAt": "2026-07-09T08:00"
              }],
              "note": {
                "id": 1,
                "content": "旧笔记",
                "backgroundArgb": -1,
                "imageUri": "content://legacy",
                "drawingJson": "[]",
                "updatedAt": "2026-07-09T08:00"
              }
            }
        """.trimIndent()

        val payload = BackupCodec.decodePayload(json)

        assertFalse(payload.todos.single().alarmReminderEnabled)
        assertEquals(0, payload.todos.single().rolloverDays)
        assertEquals("[]", payload.note?.imagesJson)
        assertEquals("{}", payload.note?.textStyleJson)
        assertEquals("content://legacy", payload.note?.imageUri)
    }

    @Test
    fun backupRoundTripKeepsRepeatAndNoteData() {
        val exportedAt = LocalDateTime.of(2026, 7, 9, 9, 0)
        val todo = testTodo(id = 8).copy(
            repeatType = TodoRepeatType.WEEKLY,
            repeatDays = "1,5",
            alarmReminderEnabled = true,
            rolloverDays = 4
        )
        val note = NoteEntity(
            content = "笔记",
            backgroundArgb = 0xFFF0FAF1.toInt(),
            imageUri = "content://legacy-image",
            imagesJson = "[{\"id\":\"a\",\"uri\":\"content://image-a\",\"x\":0.0,\"y\":0.2,\"width\":1.0}]",
            drawingJson = "[{\"points\":[]}]",
            textStyleJson = "{\"bold\":true,\"italic\":true,\"color\":-11908534}",
            updatedAt = exportedAt
        )

        val payload = BackupCodec.decodePayload(BackupCodec.encode(listOf(todo), note, exportedAt))

        assertEquals(listOf(todo), payload.todos)
        assertEquals(note, payload.note)
    }

    @Test
    fun backupRoundTripKeepsMultipleNotesAndMetadata() {
        val exportedAt = LocalDateTime.of(2026, 7, 14, 10, 30)
        val notes = listOf(
            NoteEntity(
                id = 11,
                title = "旅行计划",
                category = "STAR",
                content = "第一天",
                floatingTextJson = "[{\"id\":\"tip\",\"text\":\"带相机\",\"x\":0.1,\"y\":0.2,\"width\":0.6}]",
                createdAt = exportedAt.minusDays(2),
                updatedAt = exportedAt.minusHours(1)
            ),
            NoteEntity(
                id = 12,
                title = "采购清单",
                category = "TRIANGLE",
                content = "狗粮",
                createdAt = exportedAt.minusDays(1),
                updatedAt = exportedAt
            )
        )

        val payload = BackupCodec.decodePayload(BackupCodec.encode(emptyList(), notes, exportedAt))

        assertEquals(notes, payload.notes)
    }
}
