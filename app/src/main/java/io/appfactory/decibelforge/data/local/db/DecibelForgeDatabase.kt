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
        fun create(context: Context): DecibelForgeDatabase = Room
            .databaseBuilder(
                context.applicationContext,
                DecibelForgeDatabase::class.java,
                "decibel_forge.db",
            ).fallbackToDestructiveMigration()
            .build()
    }
}
