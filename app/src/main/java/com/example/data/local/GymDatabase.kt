package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities =
    [
      GymOwnerEntity::class,
      MemberEntity::class,
      AttendanceEntity::class,
      PaymentEntity::class,
      FollowUpEntity::class,
      RenewalReminderEntity::class,
    ],
  version = 1,
  exportSchema = false,
)
abstract class GymDatabase : RoomDatabase() {
  abstract fun ownerDao(): GymOwnerDao

  abstract fun memberDao(): MemberDao

  abstract fun attendanceDao(): AttendanceDao

  abstract fun paymentDao(): PaymentDao

  abstract fun followUpDao(): FollowUpDao

  abstract fun renewalReminderDao(): RenewalReminderDao

  companion object {
    const val SCHEMA_VERSION = 1

    @Volatile private var INSTANCE: GymDatabase? = null

    fun getInstance(context: Context): GymDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                GymDatabase::class.java,
                "gym_recovery_db",
              )
              .build()
              .also { INSTANCE = it }
        }
    }

    fun createInMemory(context: Context): GymDatabase {
      return Room.inMemoryDatabaseBuilder(context.applicationContext, GymDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    }
  }
}
