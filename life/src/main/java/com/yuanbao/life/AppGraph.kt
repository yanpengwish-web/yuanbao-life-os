package com.yuanbao.life

import android.content.Context
import androidx.room.Room
import com.yuanbao.life.data.db.LifeDatabase
import com.yuanbao.life.data.repository.LifeRepository

object AppGraph {
    @Volatile private var initialized = false
    private lateinit var appContext: Context

    val database: LifeDatabase by lazy {
        Room.databaseBuilder(appContext, LifeDatabase::class.java, "yuanbao_life.db").build()
    }

    val repository: LifeRepository by lazy { LifeRepository(database) }

    fun init(context: Context) {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    appContext = context.applicationContext
                    initialized = true
                }
            }
        }
    }
}
