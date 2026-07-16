package com.yuanbao.life.ui.component

import com.yuanbao.life.testRecord
import com.yuanbao.life.domain.model.HealthAction
import com.yuanbao.life.domain.model.LifeCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class LifeRecordCardTest {
    @Test
    fun weightBadgeUsesKilograms() {
        assertEquals("12.3kg", recordBadge(testRecord()))
    }

    @Test
    fun healthAndDogFoodBadgesUseTheirSpecificValues() {
        val health = testRecord(
            category = LifeCategory.HEALTH,
            title = "疫苗",
            numericValue = null,
            healthAction = HealthAction.VACCINE
        )
        val diet = testRecord(
            category = LifeCategory.DIET,
            title = "狗粮",
            numericValue = 80.0
        )

        assertEquals("疫苗", recordBadge(health))
        assertEquals("80g", recordBadge(diet))
        assertEquals("7月10日 09:30", recordSecondaryText(diet))
    }
}
