package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CommitteeMemberEntity::class,
        UnitEventEntity::class,
        FinanceEntryEntity::class,
        MinutesEntity::class,
        UnitSettingsEntity::class,
        LocalUserEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class UnitDatabase : RoomDatabase() {
    abstract fun committeeDao(): CommitteeDao
    abstract fun eventDao(): EventDao
    abstract fun financeDao(): FinanceDao
    abstract fun minutesDao(): MinutesDao
    abstract fun settingsDao(): SettingsDao
    abstract fun localUserDao(): LocalUserDao

    companion object {
        @Volatile
        private var INSTANCE: UnitDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE committee_members ADD COLUMN photoPath TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_users` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `username` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `passwordSalt` TEXT NOT NULL,
                        `passwordHash` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "ALTER TABLE unit_settings ADD COLUMN loggedInUserId INTEGER DEFAULT NULL"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE committee_members ADD COLUMN customRoleLabel TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE local_users ADD COLUMN customRoleLabel TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun getInstance(context: Context): UnitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UnitDatabase::class.java,
                    "paruthikode_unit.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { INSTANCE = it }
            }
        }
    }
}
