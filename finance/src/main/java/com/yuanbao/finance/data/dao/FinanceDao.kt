package com.yuanbao.finance.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.yuanbao.finance.data.entity.DcaContributionEntity
import com.yuanbao.finance.data.entity.DcaPlanEntity
import com.yuanbao.finance.data.entity.HoldingEntity
import com.yuanbao.finance.data.entity.IndexValuationEntity
import com.yuanbao.finance.data.entity.MarketNewsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
    @Query("SELECT * FROM holdings ORDER BY marketValueMinor DESC, name COLLATE NOCASE ASC")
    fun observeHoldings(): Flow<List<HoldingEntity>>

    @Query("SELECT * FROM holdings ORDER BY marketValueMinor DESC, name COLLATE NOCASE ASC")
    suspend fun getHoldingsNow(): List<HoldingEntity>

    @Query("SELECT * FROM holdings WHERE id = :id LIMIT 1")
    suspend fun getHolding(id: Long): HoldingEntity?

    @Query(
        "SELECT * FROM holdings WHERE code = :code " +
            "AND ((:accountName IS NULL AND accountName IS NULL) OR accountName = :accountName) LIMIT 1"
    )
    suspend fun findHoldingByCode(code: String, accountName: String?): HoldingEntity?

    @Query(
        "SELECT * FROM holdings WHERE name = :name COLLATE NOCASE " +
            "AND ((:accountName IS NULL AND accountName IS NULL) OR accountName = :accountName) LIMIT 1"
    )
    suspend fun findHoldingByName(name: String, accountName: String?): HoldingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolding(holding: HoldingEntity): Long

    @Update
    suspend fun updateHolding(holding: HoldingEntity)

    @Delete
    suspend fun deleteHolding(holding: HoldingEntity)

    @Query(
        "UPDATE holdings SET " +
            "marketValueMinor = marketValueMinor + :amountMinor, " +
            "costValueMinor = COALESCE(costValueMinor, marketValueMinor) + :amountMinor, " +
            "updatedAtEpochMillis = :updatedAtEpochMillis " +
            "WHERE id = :holdingId"
    )
    suspend fun addContributionToHolding(
        holdingId: Long,
        amountMinor: Long,
        updatedAtEpochMillis: Long
    ): Int

    @Query("SELECT * FROM dca_plans ORDER BY enabled DESC, createdAtEpochMillis ASC")
    fun observeDcaPlans(): Flow<List<DcaPlanEntity>>

    @Query("SELECT * FROM dca_plans WHERE enabled = 1 ORDER BY createdAtEpochMillis ASC")
    suspend fun getEnabledDcaPlans(): List<DcaPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDcaPlan(plan: DcaPlanEntity): Long

    @Update
    suspend fun updateDcaPlan(plan: DcaPlanEntity)

    @Query("DELETE FROM dca_plans WHERE id = :planId")
    suspend fun deleteDcaPlan(planId: Long)

    @Query(
        "UPDATE dca_plans SET lastAppliedDateEpochDay = :epochDay, " +
            "updatedAtEpochMillis = :updatedAtEpochMillis WHERE id = :planId"
    )
    suspend fun updateDcaLastApplied(planId: Long, epochDay: Long, updatedAtEpochMillis: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertContribution(contribution: DcaContributionEntity): Long

    @Query(
        "SELECT * FROM dca_contributions WHERE planId = :planId " +
            "ORDER BY tradingDateEpochDay DESC"
    )
    fun observeContributions(planId: Long): Flow<List<DcaContributionEntity>>

    @Query("SELECT * FROM index_valuations ORDER BY valuationPercentile ASC, displayName ASC")
    fun observeIndexValuations(): Flow<List<IndexValuationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIndexValuations(valuations: List<IndexValuationEntity>)

    @Query("DELETE FROM index_valuations")
    suspend fun deleteAllIndexValuations()

    @Query("SELECT * FROM market_news ORDER BY publishedAtEpochMillis DESC LIMIT :limit")
    fun observeMarketNews(limit: Int): Flow<List<MarketNewsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMarketNews(news: List<MarketNewsEntity>)

    @Query("DELETE FROM market_news WHERE fetchedAtEpochMillis < :olderThanEpochMillis")
    suspend fun deleteNewsOlderThan(olderThanEpochMillis: Long)
}

