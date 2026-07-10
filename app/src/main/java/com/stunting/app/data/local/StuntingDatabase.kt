package com.stunting.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.stunting.app.data.local.dao.MeasurementDao
import com.stunting.app.data.local.entity.MeasurementEntity

@Database(entities = [MeasurementEntity::class], version = 1, exportSchema = false)
abstract class StuntingDatabase : RoomDatabase() {
    abstract fun measurementDao(): MeasurementDao
}
