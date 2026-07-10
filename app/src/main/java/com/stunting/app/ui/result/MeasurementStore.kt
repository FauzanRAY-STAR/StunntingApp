package com.stunting.app.ui.result

import com.stunting.app.domain.model.Child
import com.stunting.app.domain.model.MeasurementResult
import com.stunting.app.domain.model.StuntingStatus
import com.stunting.app.domain.model.WHOStandardCalculator

data class ChildMeasurementGroup(
    val childNo: Int,
    val child: Child,
    val takes: List<MeasurementResult>
) {
    val averageHeightCm: Float
        get() = takes.map { it.estimatedHeightCm }.average().toFloat()

    val averageResult: MeasurementResult?
        get() = WHOStandardCalculator.buildResult(child, averageHeightCm)

    val zScore: Double
        get() = averageResult?.zScoreHFA ?: 0.0

    val status: StuntingStatus
        get() = averageResult?.stuntingStatus ?: StuntingStatus.NORMAL
}

data class AddTakeResult(
    val takeNumber: Int,
    val finalizedGroup: ChildMeasurementGroup?
)

object MeasurementStore {

    val childGroups = mutableListOf<ChildMeasurementGroup>()
    private val currentTakes = mutableListOf<MeasurementResult>()

    fun addTake(result: MeasurementResult): AddTakeResult {
        if (currentTakes.size >= 4) currentTakes.clear()

        currentTakes.add(result)
        val takeNumber = currentTakes.size

        val finalized = if (takeNumber == 4) {
            val group = ChildMeasurementGroup(
                childNo = childGroups.size + 1,
                child = currentTakes.first().child,
                takes = currentTakes.toList()
            )
            childGroups.add(group)
            currentTakes.clear()
            group
        } else {
            null
        }

        return AddTakeResult(takeNumber, finalized)
    }

    fun currentTakeCount(): Int = currentTakes.size

    fun clear() {
        childGroups.clear()
        currentTakes.clear()
    }
}