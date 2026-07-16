package com.yuanbao.schedule.domain.usecase

import com.yuanbao.schedule.testTodo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class CompletionRulesTest {
    @Test
    fun deleteFromActiveViewsMarksTodoCompleted() {
        val now = LocalDateTime.of(2026, 7, 9, 12, 0)
        val completed = CompletionRules.complete(testTodo(), now)
        assertTrue(completed.isCompleted)
        assertEquals(now, completed.completedAt)
        assertEquals(now, completed.updatedAt)
    }
}
