package com.yuanbao.life.data.db

import androidx.room.TypeConverter
import com.yuanbao.life.domain.model.HealthAction
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.domain.model.MealType
import java.time.LocalDateTime

class Converters {
    @TypeConverter
    fun localDateTimeToString(value: LocalDateTime?): String? = value?.toString()

    @TypeConverter
    fun stringToLocalDateTime(value: String?): LocalDateTime? = value?.let(LocalDateTime::parse)

    @TypeConverter
    fun categoryToString(value: LifeCategory?): String? = value?.name

    @TypeConverter
    fun stringToCategory(value: String?): LifeCategory? = value?.let(LifeCategory::valueOf)

    @TypeConverter
    fun healthActionToString(value: HealthAction?): String? = value?.name

    @TypeConverter
    fun stringToHealthAction(value: String?): HealthAction? = value?.let(HealthAction::valueOf)

    @TypeConverter
    fun mealTypeToString(value: MealType?): String? = value?.name

    @TypeConverter
    fun stringToMealType(value: String?): MealType? = value?.let(MealType::valueOf)
}
