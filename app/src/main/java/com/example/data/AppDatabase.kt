package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ClaimEntity::class, ExpenseItemEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun claimDao(): ClaimDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private fun getExistingColumns(db: SupportSQLiteDatabase, tableName: String): Set<String> {
            val columns = mutableSetOf<String>()
            db.query("PRAGMA table_info(`$tableName`)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                if (nameIndex >= 0) {
                    while (cursor.moveToNext()) {
                        columns.add(cursor.getString(nameIndex))
                    }
                }
            }
            return columns
        }

        private fun migrateToLatestSchema(db: SupportSQLiteDatabase) {
            val claimCols = getExistingColumns(db, "rendiciones")
            if (claimCols.isNotEmpty()) {
                if ("currency" !in claimCols) {
                    db.execSQL("ALTER TABLE rendiciones ADD COLUMN currency TEXT NOT NULL DEFAULT 'CLP'")
                }
                if ("status" !in claimCols) {
                    db.execSQL("ALTER TABLE rendiciones ADD COLUMN status TEXT NOT NULL DEFAULT 'REGISTRADA'")
                }
                if ("notes" !in claimCols) {
                    db.execSQL("ALTER TABLE rendiciones ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                }
                if ("hasAdvance" !in claimCols) {
                    db.execSQL("ALTER TABLE rendiciones ADD COLUMN hasAdvance INTEGER NOT NULL DEFAULT 0")
                }
                if ("advanceAmount" !in claimCols) {
                    db.execSQL("ALTER TABLE rendiciones ADD COLUMN advanceAmount REAL NOT NULL DEFAULT 0.0")
                }
            }

            val expenseCols = getExistingColumns(db, "gastos")
            if (expenseCols.isNotEmpty()) {
                if ("taxAmount" !in expenseCols) {
                    db.execSQL("ALTER TABLE gastos ADD COLUMN taxAmount REAL NOT NULL DEFAULT 0.0")
                }
                if ("imageUri" !in expenseCols) {
                    db.execSQL("ALTER TABLE gastos ADD COLUMN imageUri TEXT")
                }
                if ("notes" !in expenseCols) {
                    db.execSQL("ALTER TABLE gastos ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                }
                if ("status" !in expenseCols) {
                    db.execSQL("ALTER TABLE gastos ADD COLUMN status TEXT NOT NULL DEFAULT 'PENDIENTE'")
                }
                if ("rejectionReason" !in expenseCols) {
                    db.execSQL("ALTER TABLE gastos ADD COLUMN rejectionReason TEXT NOT NULL DEFAULT ''")
                }
                if ("submitterResponse" !in expenseCols) {
                    db.execSQL("ALTER TABLE gastos ADD COLUMN submitterResponse TEXT NOT NULL DEFAULT ''")
                }
                if ("replacementImageUri" !in expenseCols) {
                    db.execSQL("ALTER TABLE gastos ADD COLUMN replacementImageUri TEXT")
                }
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                migrateToLatestSchema(db)
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                migrateToLatestSchema(db)
            }
        }

        private val MIGRATION_1_3 = object : Migration(1, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                migrateToLatestSchema(db)
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rendiciones_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_1_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
