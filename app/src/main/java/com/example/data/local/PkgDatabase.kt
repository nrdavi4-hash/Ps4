package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PkgEntity::class], version = 2, exportSchema = false)
abstract class PkgDatabase : RoomDatabase() {
    abstract fun pkgDao(): PkgDao

    companion object {
        @Volatile
        private var instance: PkgDatabase? = null

        fun getInstance(context: Context): PkgDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PkgDatabase::class.java,
                    "pkgbridge_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
