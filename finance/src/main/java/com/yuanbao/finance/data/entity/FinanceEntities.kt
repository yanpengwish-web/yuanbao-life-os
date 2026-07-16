package com.yuanbao.finance.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "holdings",
    indices = [
        Index(value = ["code", "accountName"]),
        Index(value = ["updatedAtEpochMillis"])
    ]
)
data class HoldingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val code: String? = null,
    val assetType: String,
    val market: String,
    val currency: String,
    val marketValueMinor: Long,
    val costValueMinor: Long? = null,
    val quantity: Double? = null,
    val source: String,
    val accountName: String? = null,
    val riskWeightOverride: Double? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "dca_plans",
    foreignKeys = [
        ForeignKey(
            entity = HoldingEntity::class,
            parentColumns = ["id"],
            childColumns = ["holdingId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["holdingId"]), Index(value = ["enabled"])]
)
data class DcaPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val holdingId: Long,
    val amountMinor: Long,
    val frequency: String,
    val enabled: Boolean,
    val startDateEpochDay: Long,
    val lastAppliedDateEpochDay: Long? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "dca_contributions",
    foreignKeys = [
        ForeignKey(
            entity = DcaPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = HoldingEntity::class,
            parentColumns = ["id"],
            childColumns = ["holdingId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["planId", "tradingDateEpochDay"], unique = true),
        Index(value = ["holdingId"])
    ]
)
data class DcaContributionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val planId: Long,
    val holdingId: Long,
    val tradingDateEpochDay: Long,
    val amountMinor: Long,
    val createdAtEpochMillis: Long
)

@Entity(tableName = "index_valuations")
data class IndexValuationEntity(
    @PrimaryKey val indexCode: String,
    val displayName: String,
    val market: String,
    val valuationPercentile: Double,
    val peTtm: Double? = null,
    val pbMrq: Double? = null,
    val band: String,
    val sourceName: String,
    val sourceUrl: String? = null,
    val asOfDateEpochDay: Long,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "market_news",
    indices = [Index(value = ["publishedAtEpochMillis"]), Index(value = ["category"])]
)
data class MarketNewsEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val category: String,
    val importance: String,
    val sourceName: String,
    val sourceUrl: String? = null,
    val publishedAtEpochMillis: Long,
    val fetchedAtEpochMillis: Long
)

