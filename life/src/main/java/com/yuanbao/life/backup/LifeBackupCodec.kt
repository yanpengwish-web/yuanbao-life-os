package com.yuanbao.life.backup

import com.yuanbao.life.data.entity.LifeRecordEntity
import com.yuanbao.life.domain.model.HealthAction
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.domain.model.MealType
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime

object LifeBackupCodec {
    const val VERSION = 1

    fun encode(records: List<LifeRecordEntity>, exportedAt: LocalDateTime): String {
        val root = JSONObject()
            .put("version", VERSION)
            .put("exportedAt", exportedAt.toString())
            .put("records", JSONArray())
        val array = root.getJSONArray("records")
        records.forEach { record -> array.put(record.toJson()) }
        return root.toString(2)
    }

    fun decode(json: String): List<LifeRecordEntity> {
        val root = JSONObject(json)
        require(root.getInt("version") == VERSION) { "不支持的备份版本" }
        val array = root.getJSONArray("records")
        return buildList {
            for (index in 0 until array.length()) {
                add(array.getJSONObject(index).toRecord())
            }
        }
    }
}

private fun LifeRecordEntity.toJson(): JSONObject {
    return JSONObject()
        .put("id", id)
        .put("category", category.name)
        .put("title", title)
        .put("details", details)
        .put("occurredAt", occurredAt.toString())
        .put("numericValue", numericValue)
        .put("numericUnit", numericUnit)
        .put("healthAction", healthAction?.name)
        .put("mealType", mealType?.name)
        .put("place", place)
        .put("createdAt", createdAt.toString())
        .put("updatedAt", updatedAt.toString())
}

private fun JSONObject.toRecord(): LifeRecordEntity {
    return LifeRecordEntity(
        id = optLong("id", 0L),
        category = LifeCategory.valueOf(getString("category")),
        title = getString("title"),
        details = optNullableString("details"),
        occurredAt = LocalDateTime.parse(getString("occurredAt")),
        numericValue = optNullableDouble("numericValue"),
        numericUnit = optNullableString("numericUnit"),
        healthAction = optNullableString("healthAction")?.let(HealthAction::valueOf),
        mealType = optNullableString("mealType")?.let(MealType::valueOf),
        place = optNullableString("place"),
        createdAt = LocalDateTime.parse(getString("createdAt")),
        updatedAt = LocalDateTime.parse(getString("updatedAt"))
    )
}

private fun JSONObject.optNullableString(name: String): String? {
    return if (!has(name) || isNull(name)) null else getString(name)
}

private fun JSONObject.optNullableDouble(name: String): Double? {
    return if (!has(name) || isNull(name)) null else getDouble(name)
}
