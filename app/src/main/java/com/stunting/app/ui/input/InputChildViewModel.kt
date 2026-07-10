package com.stunting.app.ui.input

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.stunting.app.domain.model.Child
import com.stunting.app.domain.model.Gender
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class InputChildViewModel @Inject constructor() : ViewModel() {

    private val _cameraHeightCm = MutableLiveData<Float?>(null)
    private val _distanceCm = MutableLiveData<Float?>(null)

    val isFormValid: LiveData<Boolean> = MediatorLiveData<Boolean>().apply {
        val update = {
            val camOk = _cameraHeightCm.value?.let { it in 50f..200f } == true
            val distOk = _distanceCm.value?.let { it in 50f..500f } == true
            value = camOk && distOk
        }

        addSource(_cameraHeightCm) { update() }
        addSource(_distanceCm) { update() }
    }

    fun setCameraHeight(h: Float?) {
        _cameraHeightCm.value = h
    }

    fun setDistance(d: Float?) {
        _distanceCm.value = d
    }

    fun getCameraHeightCm(): Float = _cameraHeightCm.value ?: 100f

    fun getDistanceCm(): Float = _distanceCm.value ?: 150f

    fun buildChild(
        gender: Gender,
        ageMonths: Int
    ): Child {

        return Child(
            name = "Objek Pengukuran",
            ageMonths = ageMonths,
            gender = gender
        )
    }

    fun reset() {
        _cameraHeightCm.value = null
        _distanceCm.value = null
    }
}