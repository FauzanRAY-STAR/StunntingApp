package com.stunting.app.data.repository

import com.stunting.app.data.local.dao.MeasurementDao
import com.stunting.app.data.local.entity.MeasurementEntity
import com.stunting.app.domain.model.Child
import com.stunting.app.domain.model.Gender
import com.stunting.app.domain.model.MeasurementResult
import com.stunting.app.domain.model.StuntingStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MeasurementRepository @Inject constructor(
    private val dao: MeasurementDao
) {
    suspend fun saveMeasurement(result: MeasurementResult): Long {
        return dao.insert(
            MeasurementEntity(
                childName = result.child.name,
                ageMonths = result.child.ageMonths,
                gender = result.child.gender.name,
                estimatedHeightCm = result.estimatedHeightCm,
                zScoreHFA = result.zScoreHFA,
                stuntingStatus = result.stuntingStatus.name,
                timestamp = result.timestamp
            )
        )
    }

    fun getAllMeasurements(): Flow<List<MeasurementResult>> =
        dao.getAllMeasurements().map { list -> list.mapNotNull { it.toDomain() } }

    suspend fun deleteAllMeasurements() {
        dao.deleteAll()
    }

    private fun MeasurementEntity.toDomain(): MeasurementResult? {
        val g = runCatching { Gender.valueOf(gender) }.getOrNull() ?: return null
        val s = runCatching { StuntingStatus.valueOf(stuntingStatus) }.getOrNull() ?: return null
        return MeasurementResult(
            child = Child(childName, ageMonths, g),
            estimatedHeightCm = estimatedHeightCm,
            zScoreHFA = zScoreHFA,
            stuntingStatus = s,
            timestamp = timestamp
        )
    }
}
