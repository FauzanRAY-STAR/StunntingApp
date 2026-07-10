package com.stunting.app.domain.model

import com.stunting.app.R

data class MeasurementResult(
    val child: Child,
    val estimatedHeightCm: Float,
    val zScoreHFA: Double,
    val stuntingStatus: StuntingStatus,
    val timestamp: Long = System.currentTimeMillis()
)

enum class StuntingStatus {
    SEVERELY_STUNTED,
    STUNTED,
    NORMAL,
    TALL;

    fun displayName(): String = when (this) {
        SEVERELY_STUNTED -> "Stunting Berat"
        STUNTED          -> "Stunting"
        NORMAL           -> "Normal"
        TALL             -> "Tinggi"
    }

    fun colorHex(): String = when (this) {
        SEVERELY_STUNTED -> "#C62828"
        STUNTED          -> "#E65100"
        NORMAL           -> "#2E7D32"
        TALL             -> "#1565C0"
    }

    companion object {
        fun fromZScore(zScore: Double): StuntingStatus = when {
            zScore < -3.0 -> SEVERELY_STUNTED
            zScore < -2.0 -> STUNTED
            zScore > 2.0  -> TALL
            else          -> NORMAL
        }
    }
}
