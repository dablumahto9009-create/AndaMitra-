package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ShedEntity::class,
        DailyLogEntity::class,
        FeedStockTransactionEntity::class,
        EggSaleEntity::class,
        TraderPaymentEntity::class,
        ExpenseEntity::class,
        VaccinationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun farmDao(): FarmDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "andamitra_farm.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
