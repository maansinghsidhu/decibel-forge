package io.appfactory.decibelforge.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        AcousticSessionEntity::class,
        SessionSampleEntity::class,
        IncidentMarkerEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(AcousticConverters::class)
abstract class DecibelForgeDatabase : RoomDatabase() {
    abstract fun acousticSessionDao(): AcousticSessionDao

    companion object {
        @Volatile
        private var instance: DecibelForgeDatabase? = null

        fun getInstance(context: Context): DecibelForgeDatabase = instance ?: synchronized(this) {
            instance ?: Room
                .databaseBuilder(
                    context.applicationContext,
                    DecibelForgeDatabase::class.java,
                    "decibel_forge.db",
                ).fallbackToDestructiveMigration()
                .build()
                .also { instance = it }
        }
    }
}
