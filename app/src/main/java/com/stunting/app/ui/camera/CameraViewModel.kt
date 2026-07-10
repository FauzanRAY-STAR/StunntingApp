package com.stunting.app.ui.camera

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.stunting.app.data.repository.MeasurementRepository
import com.stunting.app.domain.model.Child
import com.stunting.app.domain.model.MeasurementResult
import com.stunting.app.domain.model.WHOStandardCalculator
import com.stunting.app.domain.usecase.HeightEstimator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val heightEstimator: HeightEstimator,
    private val repository: MeasurementRepository
) : ViewModel() {

    private val _estimatedHeight = MutableLiveData<Float?>(null)
    val estimatedHeight: LiveData<Float?> = _estimatedHeight

    private val _isPoseDetected = MutableLiveData(false)
    val isPoseDetected: LiveData<Boolean> = _isPoseDetected

    private val _navigationEvent = MutableLiveData<MeasurementResult?>(null)
    val navigationEvent: LiveData<MeasurementResult?> = _navigationEvent

    private val heightBuffer = ArrayDeque<Float>()
    private var latestSmoothedHeight: Float? = null
    private var lastUiUpdateMillis = 0L

    private companion object {
        const val MAX_BUFFER = 15
        const val MIN_STABLE_BUFFER = 4
        const val UI_UPDATE_INTERVAL_MS = 700L
    }

    fun onPoseDetected(
        landmarks: List<NormalizedLandmark>,
        imageWidth: Int,
        imageHeight: Int,
        cameraHeightCm: Float,
        distanceCm: Float
    ) {
        val isValid = heightEstimator.isPoseValid(landmarks)
        _isPoseDetected.postValue(isValid)

        if (!isValid) {
            latestSmoothedHeight = null
            _estimatedHeight.postValue(null)
            return
        }

        val raw = heightEstimator.estimate(
            landmarks = landmarks,
            imageHeightPx = imageHeight,
            imageWidthPx = imageWidth,
            cameraHeightCm = cameraHeightCm,
            distanceCm = distanceCm
        ) ?: return

        if (heightBuffer.size >= MAX_BUFFER) heightBuffer.removeFirst()
        heightBuffer.addLast(raw)

        if (heightBuffer.size < MIN_STABLE_BUFFER) {
            latestSmoothedHeight = null
            _estimatedHeight.postValue(null)
            return
        }

        val smoothed = heightBuffer.robustAverage()
        latestSmoothedHeight = smoothed

        val now = System.currentTimeMillis()
        if (now - lastUiUpdateMillis >= UI_UPDATE_INTERVAL_MS) {
            _estimatedHeight.postValue(smoothed)
            lastUiUpdateMillis = now
        }
    }

    fun onPoseLost() {
        _isPoseDetected.postValue(false)
        heightBuffer.clear()
        latestSmoothedHeight = null
        _estimatedHeight.postValue(null)
    }

    fun captureResult(child: Child) {
        val heightCm = _estimatedHeight.value ?: return
        val result = WHOStandardCalculator.buildResult(child, heightCm) ?: return

        heightBuffer.clear()
        latestSmoothedHeight = null
        _estimatedHeight.value = null
        _navigationEvent.value = result
    }

    fun saveResult(result: MeasurementResult) {
        viewModelScope.launch {
            repository.saveMeasurement(result)
        }
    }

    fun clearNavigationEvent() {
        _navigationEvent.value = null
    }

    private fun ArrayDeque<Float>.robustAverage(): Float {
        val sorted = toList().sorted()
        val trimmed = if (sorted.size >= MIN_STABLE_BUFFER) {
            sorted.drop(1).dropLast(1)
        } else {
            sorted
        }
        return trimmed.average().toFloat()
    }
}
