package com.yuanbao.finance.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.yuanbao.finance.data.dao.FinanceDao
import com.yuanbao.finance.data.entity.DcaContributionEntity
import com.yuanbao.finance.data.entity.DcaPlanEntity
import com.yuanbao.finance.data.entity.HoldingEntity
import com.yuanbao.finance.data.entity.IndexValuationEntity
import com.yuanbao.finance.data.entity.MarketNewsEntity

@Database(
    entities = [
        HoldingEntity::class,
        DcaPlanEntity::class,
        DcaContributionEntity::class,
        IndexValuationEntity::class,
        MarketNewsEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun financeDao(): FinanceDao
}

