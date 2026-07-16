package com.yuanbao.schedule

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.yuanbao.schedule.data.db.AppDatabase
import com.yuanbao.schedule.data.repository.TodoRepository
import com.yuanbao.schedule.notification.ReminderScheduler
import com.yuanbao.schedule.settings.SettingsRepository

object AppGraph {
    @Volatile private var initialized = false
    private lateinit var appContext: Context

    val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, "yuanbao_schedule.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .build()
    }

    val repository: TodoRepository by lazy { TodoRepository(database) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(appContext) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }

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

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE todos ADD COLUMN repeatType TEXT NOT NULL DEFAULT 'OFF'")
            db.execSQL("ALTER TABLE todos ADD COLUMN repeatDays TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE todos ADD COLUMN repeatDayOfMonth INTEGER")
            db.execSQL("ALTER TABLE todos ADD COLUMN repeatMonth INTEGER")
            db.execSQL("ALTER TABLE todos ADD COLUMN repeatMonthDay INTEGER")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS notes (" +
                    "id INTEGER NOT NULL, " +
                    "content TEXT NOT NULL, " +
                    "backgroundArgb INTEGER NOT NULL, " +
                    "imageUri TEXT, " +
                    "drawingJson TEXT NOT NULL, " +
                    "updatedAt TEXT NOT NULL, " +
                    "PRIMARY KEY(id))"
            )
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE todos ADD COLUMN alarmReminderEnabled INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE todos ADD COLUMN rolloverDays INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE notes ADD COLUMN imagesJson TEXT NOT NULL DEFAULT '[]'")
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE notes ADD COLUMN textStyleJson TEXT NOT NULL DEFAULT '{}'")
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE notes ADD COLUMN title TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE notes ADD COLUMN category TEXT NOT NULL DEFAULT 'SQUARE'")
            db.execSQL("ALTER TABLE notes ADD COLUMN floatingTextJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE notes ADD COLUMN createdAt TEXT NOT NULL DEFAULT '1970-01-01T00:00'")
            db.execSQL("UPDATE notes SET createdAt = updatedAt")
        }
    }
}
