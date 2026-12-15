package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
  entities = [DailyLogEntity::class, CyclePeriodEntity::class],
  version = 1,
  exportSchema = false,
)
@TypeConverters(LunelleConverters::class)
abstract class LunelleDatabase : RoomDatabase() {
  abstract fun lunelleDao(): LunelleDao

  companion object {
    @Volatile private var instance: LunelleDatabase? = null

    fun getInstance(context: Context): LunelleDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                LunelleDatabase::class.java,
                "lunelle_offline.db",
              )
              .build()
              .also { instance = it }
        }
    }
  }
}
