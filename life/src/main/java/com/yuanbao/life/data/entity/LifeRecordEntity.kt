package com.yuanbao.life.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.yuanbao.life.domain.model.HealthAction
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.domain.model.MealType
import java.time.LocalDateTime

@Entity(tableName = "life_records")
data class LifeRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: LifeCategory,
    val title: String,
    val details: String? = null,
    val occurredAt: LocalDateTime,
    val numericValue: Double? = null,
    val numericUnit: String? = null,
    val healthAction: HealthAction? = null,
    val mealType: MealType? = null,
    val place: String? = null,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
)
