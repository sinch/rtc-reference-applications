package com.sinch.rtc.vvc.reference.app.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sinch.rtc.vvc.reference.app.application.Constants
import com.sinch.rtc.vvc.reference.app.domain.calls.CallDao
import com.sinch.rtc.vvc.reference.app.domain.calls.CallItem
import com.sinch.rtc.vvc.reference.app.domain.user.User
import com.sinch.rtc.vvc.reference.app.domain.user.UserDao


@Database(entities = [User::class, CallItem::class], version = 4, exportSchema = false)
abstract class RTCVoiceVideoAppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun callDao(): CallDao

    companion object {

        private const val DATABASE_NAME = "RTCVoiceVideoAppDatabase"

        private var INSTANCE: RTCVoiceVideoAppDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE ${Constants.CALL_HISTORY_ITEMS_TABLE_NAME} ADD COLUMN serviceId TEXT"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE ${Constants.CALL_HISTORY_ITEMS_TABLE_NAME} ADD COLUMN dialOptions TEXT"
                )
            }
        }

        fun getDatabase(context: Context): RTCVoiceVideoAppDatabase {
            if (INSTANCE == null) {
                synchronized(RTCVoiceVideoAppDatabase::class) {
                    if (INSTANCE == null) {
                        INSTANCE = Room.databaseBuilder(
                            context.applicationContext,
                            RTCVoiceVideoAppDatabase::class.java,
                            DATABASE_NAME
                        )
                            .allowMainThreadQueries() //Since this is a reference app with relatively small database for simplicity we allow queries on main thread
                            .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                            .fallbackToDestructiveMigrationFrom(1)
                            .fallbackToDestructiveMigrationOnDowngrade()
                            .build()
                    }
                }
            }
            return INSTANCE!!
        }
    }

}
