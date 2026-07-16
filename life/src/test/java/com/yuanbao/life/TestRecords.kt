package com.yuanbao.life

import com.yuanbao.life.data.entity.LifeRecordEntity
import com.yuanbao.life.domain.model.HealthAction
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.domain.model.MealType
import java.time.LocalDateTime

fun testRecord(
    id: Long = 1,
    category: LifeCategory = LifeCategory.WEIGHT,
    title: String = "体重记录",
    numericValue: Double? = 12.3,
    healthAction: HealthAction? = null,
    mealType: MealType? = null,
    place: String? = null
): LifeRecordEntity {
    val now = LocalDateTime.of(2026, 7, 10, 9, 30)
    return LifeRecordEntity(
        id = id,
        category = category,
        title = title,
        details = "测试备注",
        occurredAt = now,
        numericValue = numericValue,
        numericUnit = when {
            numericValue == null -> null
            category == LifeCategory.WEIGHT -> "kg"
            category == LifeCategory.DIET -> "g"
            else -> null
        },
        healthAction = healthAction,
        mealType = mealType,
        place = place,
        createdAt = now,
        updatedAt = now
    )
}
