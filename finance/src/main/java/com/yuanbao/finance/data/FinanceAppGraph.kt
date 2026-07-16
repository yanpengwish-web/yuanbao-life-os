package com.yuanbao.finance.data

import android.content.Context
import androidx.room.Room
import com.yuanbao.finance.data.db.FinanceDatabase
import com.yuanbao.finance.data.repository.FinanceRepository

object FinanceAppGraph {
    @Volatile
    private var applicationContext: Context? = null

    fun init(context: Context) {
        if (applicationContext == null) {
            synchronized(this) {
                if (applicationContext == null) {
                    applicationContext = context.applicationContext
                }
            }
        }
    }

    val database: FinanceDatabase by lazy {
        val context = checkNotNull(applicationContext) {
            "FinanceAppGraph.init(context) must be called before accessing the database"
        }
        Room.databaseBuilder(context, FinanceDatabase::class.java, "yuanbao_finance.db").build()
    }

    val repository: FinanceRepository by lazy { FinanceRepository(database) }
}

