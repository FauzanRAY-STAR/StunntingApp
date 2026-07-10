package com.stunting.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "measurements")
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val childName: String,
    val ageMonths: Int,
    val gender: String,
    val estimatedHeightCm: Float,
    val zScoreHFA: Double,
    val stuntingStatus: String,
    val timestamp: Long
)
