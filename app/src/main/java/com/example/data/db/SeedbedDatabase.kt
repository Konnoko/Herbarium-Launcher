package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LauncherPageEntity::class,
        HomeItemEntity::class,
        FolderEntity::class,
        FolderItemEntity::class,
        AppOverrideEntity::class,
        BluetoothDeviceOverrideEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SeedbedDatabase : RoomDatabase() {
    abstract fun seedbedDao(): SeedbedDao

    companion object {
        @Volatile
        private var INSTANCE: SeedbedDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE folders ADD COLUMN fillBackground INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS bluetooth_device_overrides (" +
                        "`address` TEXT NOT NULL PRIMARY KEY, " +
                        "`customName` TEXT, " +
                        "`customType` TEXT)"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE home_items ADD COLUMN sendToBack INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): SeedbedDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SeedbedDatabase::class.java,
                    "seedbed_launcher.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
