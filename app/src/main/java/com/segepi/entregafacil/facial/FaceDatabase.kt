package com.segepi.entregafacil.facial

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [FaceBiometriaEntity::class], version = 1)
abstract class FaceDatabase : RoomDatabase() {

    abstract fun dao(): FaceBiometriaDao

    companion object {
        @Volatile private var INSTANCE: FaceDatabase? = null

        fun get(context: Context): FaceDatabase = INSTANCE ?: synchronized(this) {
            Room.databaseBuilder(
                context.applicationContext,
                FaceDatabase::class.java,
                "face_db"
            ).build().also { INSTANCE = it }
        }
    }
}
