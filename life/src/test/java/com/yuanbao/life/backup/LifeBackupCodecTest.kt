package com.yuanbao.life.backup

import com.yuanbao.life.testRecord
import com.yuanbao.life.domain.model.HealthAction
import com.yuanbao.life.domain.model.LifeCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDateTime

class LifeBackupCodecTest {
    @Test
    fun backupRoundTripKeepsEveryCategoryField() {
        val exportedAt = LocalDateTime.of(2026, 7, 10, 10, 0)
        val records = listOf(
            testRecord(),
            testRecord(
                id = 2,
                category = LifeCategory.HEALTH,
                title = "犬六联",
                numericValue = null,
                healthAction = HealthAction.VACCINE
            ),
            testRecord(
                id = 3,
                category = LifeCategory.FOOTPRINT,
                title = "滨江公园",
                numericValue = null,
                place = "滨江公园"
            )
        )

        val restored = LifeBackupCodec.decode(LifeBackupCodec.encode(records, exportedAt))

        assertEquals(records, restored)
    }

    @Test
    fun unknownBackupVersionFailsFast() {
        val json = """{"version":9,"records":[]}"""

        assertThrows(IllegalArgumentException::class.java) {
            LifeBackupCodec.decode(json)
        }
    }
}
