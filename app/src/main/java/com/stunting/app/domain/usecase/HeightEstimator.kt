package com.stunting.app.domain.usecase

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.stunting.app.util.PoseLandmarkIndex
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Estimasi tinggi badan menggunakan rumus perspektif geometri kamera.
 *
 * Rumus utama (dengan jarak):
 *   realHeight = (pixelHeight / imageHeightPx) × (cameraHeightCm × distanceCm)
 *                / sqrt(cameraHeightCm² + distanceCm²) × correctionFactor
 *
 * Perbaikan dari versi sebelumnya:
 * 1. Memasukkan parameter jarak kamera ke subjek
 * 2. Estimasi puncak kepala (vertex) dari landmark MediaPipe
 *    karena MediaPipe tidak memiliki landmark puncak kepala secara langsung
 * 3. Koreksi perspektif berdasarkan posisi aktual subjek di frame
 */
class HeightEstimator {

    companion object {
        private const val MIN_VISIBILITY = 0.5f // landmark hanya dipakai kalau tingkat keterlihatan 50%

        // Landmark yang digunakan untuk estimasi posisi kepala
        private val HEAD_LANDMARKS = listOf(
            PoseLandmarkIndex.NOSE,
            PoseLandmarkIndex.LEFT_EAR,
            PoseLandmarkIndex.RIGHT_EAR,
            PoseLandmarkIndex.LEFT_EYE,
            PoseLandmarkIndex.RIGHT_EYE
        )

       // Ini mengambil titik tumit kiri dan kanan.
        private val HEEL_LANDMARKS = listOf(
            PoseLandmarkIndex.LEFT_HEEL,
            PoseLandmarkIndex.RIGHT_HEEL
        )

        private val FOOT_LANDMARKS = listOf(
            PoseLandmarkIndex.LEFT_FOOT_INDEX,
            PoseLandmarkIndex.RIGHT_FOOT_INDEX
        )

        /**
         * Offset estimasi puncak kepala dari hidung.
         * Rata-rata jarak hidung ke puncak kepala manusia dewasa ≈ 13 cm
         * Proporsi terhadap tinggi badan ≈ 0.076 (7.6%)
         * Dalam normalized frame, diestimasi dari jarak hidung-telinga.
         */
        private const val HEAD_TOP_RATIO = 0.13f  // 13% dari tinggi badan

        // Sanity check range - diperluas untuk testing orang dewasa
        private const val MIN_HEIGHT_CM = 50f
        private const val MAX_HEIGHT_CM = 220f
    }

    /**
     * Estimasi tinggi badan dengan rumus perspektif geometri yang diperbaiki.
     *
     * Rumus:
     *   Menggunakan similar triangles (segitiga sebangun):
     *   realHeight / distanceCm = pixelHeight / focalLengthPx
     *
     *   Karena focal length tidak diketahui, kita derivasi dari ground plane:
     *   focalLengthPx = (heelYFromCenter × distanceCm) / cameraHeightCm
     *
     *   Sehingga:
     *   realHeight = (pixelBodyHeight × cameraHeightCm) / heelYFromCenter
     *              × (distanceCm / sqrt(distanceCm² + cameraHeightCm²))
     *              × perspectiveCorrection
     *
     * @param landmarks        33 normalized landmark dari MediaPipe
     * @param imageHeightPx    tinggi frame dalam piksel
     * @param imageWidthPx     lebar frame dalam piksel
     * @param cameraHeightCm   tinggi kamera dari lantai (cm)
     * @param distanceCm       jarak horizontal kamera ke subjek (cm)
     * @return estimasi tinggi badan dalam cm, null jika tidak valid
     */
    fun estimate(
        landmarks: List<NormalizedLandmark>,
        imageHeightPx: Int,
        imageWidthPx: Int,
        cameraHeightCm: Float,
        distanceCm: Float
    ): Float? {
        if (landmarks.size < 33) return null
        if (imageHeightPx <= 0 || imageWidthPx <= 0) return null
        if (cameraHeightCm <= 0f || distanceCm <= 0f) return null

        // 1. Dapatkan posisi titik terendah (tumit/kaki)
        val heelYNorm  = getLowestFootY(landmarks) ?: return null

        // 2. Dapatkan posisi landmark kepala paling atas (mata/telinga/hidung)
        val noseYNorm  = getNoseY(landmarks) ?: return null
        val headTopYNorm = estimateHeadTop(landmarks, noseYNorm)

        // 3. Konversi ke piksel
        val headTopYPx = headTopYNorm * imageHeightPx
        val heelYPx    = heelYNorm * imageHeightPx

        // 4. Tinggi tubuh dalam piksel
        val bodyHeightPx = heelYPx - headTopYPx
        if (bodyHeightPx <= 0) return null

        // 5. Posisi tumit dari pusat frame (dalam piksel)
        //    Pusat frame = 0.5 * imageHeightPx
        val heelYFromCenterPx = (heelYNorm - 0.5f) * imageHeightPx
        if (heelYFromCenterPx <= 0) return null

        // 6. Rumus perspektif dengan koreksi jarak:
        //    Derivasi dari similar triangles + ground plane constraint
        //
        //    Jarak slant (diagonal) dari kamera ke titik tumit di lantai:
        //    slantDist = sqrt(distanceCm² + cameraHeightCm²)
        //
        //    Estimated focal length dari ground plane:
        //    focalPx = heelYFromCenterPx × slantDist / cameraHeightCm
        //
        //    Real height dari similar triangles:
        //    realHeight = bodyHeightPx × slantDist / focalPx
        //               = bodyHeightPx × cameraHeightCm / heelYFromCenterPx

        val slantDistanceCm = sqrt((distanceCm * distanceCm) + (cameraHeightCm * cameraHeightCm))
        val distanceCorrection = distanceCm / slantDistanceCm
        val horizontalOffsetNorm = abs(averageVisibleFootX(landmarks) - 0.5f)
        val perspectiveCorrection = 1f + (horizontalOffsetNorm * 0.12f)

        val estimatedHeightCm =
            (bodyHeightPx * cameraHeightCm / heelYFromCenterPx) *
                distanceCorrection *
                perspectiveCorrection

        // 8. Sanity check
        if (estimatedHeightCm < MIN_HEIGHT_CM || estimatedHeightCm > MAX_HEIGHT_CM) return null

        return estimatedHeightCm
    }


    // MediaPipe memberikan posisi kepala dan kaki dalam bentuk rasio terhadap tinggi gambar.
    // Rasio tersebut dikalikan dengan tinggi frame kamera sehingga diperoleh posisi landmark dalam piksel,
    // lalu selisih antara kepala dan kaki menjadi tinggi tubuh dalam piksel.



    /**
     * Estimasi posisi puncak kepala (vertex/top of head).
     * MediaPipe tidak memiliki landmark untuk puncak kepala,
     * sehingga kita estimasi dari:
     * 1. Jarak vertikal hidung ke telinga (sebagai estimasi ukuran kepala)
     * 2. Menambahkan offset ke atas dari hidung
     *
     * Rata-rata proporsi anatomi manusia:
     * - Jarak puncak kepala ke dagu ≈ 1/8 tinggi badan
     * - Jarak hidung ke puncak kepala ≈ 55% dari tinggi kepala
     */



    // Fungsi estimateHeadTop() digunakan untuk memperkirakan posisi puncak kepala karena MediaPipe
    // tidak menyediakan landmark puncak kepala secara langsung. Sistem menggunakan posisi hidung dan telinga yang terdeteksi oleh MediaPipe.
    // Jarak antara hidung dan telinga digunakan untuk memperkirakan posisi puncak kepala secara adaptif.
    // Jika telinga tidak terdeteksi, sistem menggunakan nilai cadangan HEAD_TOP_RATIO agar proses estimasi tinggi badan tetap dapat dilakukan.
    private fun estimateHeadTop(
        landmarks: List<NormalizedLandmark>,
        noseYNorm: Float
    ): Float {
        // Ambil posisi telinga untuk estimasi ukuran kepala
        val leftEarY  = landmarks.getOrNull(PoseLandmarkIndex.LEFT_EAR)
            ?.takeIf { it.visibility().orElse(0f) >= MIN_VISIBILITY }?.y()
        val rightEarY = landmarks.getOrNull(PoseLandmarkIndex.RIGHT_EAR)
            ?.takeIf { it.visibility().orElse(0f) >= MIN_VISIBILITY }?.y()

        // Menghitung rata-rata telinga
        val earYNorm = when {
            leftEarY != null && rightEarY != null -> (leftEarY + rightEarY) / 2f
            leftEarY != null -> leftEarY
            rightEarY != null -> rightEarY
            else -> null
        }

        return if (earYNorm != null) {
            // Jarak hidung ke telinga dalam normalized coords
            val noseToEarDist = abs(noseYNorm - earYNorm)
            // Puncak kepala ≈ 1.2× jarak hidung-telinga di atas hidung
            noseYNorm - (noseToEarDist * 0.9f)
        } else {
            // Fallback: offset tetap sebesar HEAD_TOP_RATIO
            // (estimasi kasar tanpa data telinga)
            noseYNorm - HEAD_TOP_RATIO
        }
    }

    /**
     * Dapatkan Y normalized paling atas (paling kecil) dari landmark hidung.
     */
    private fun getNoseY(landmarks: List<NormalizedLandmark>): Float? =
        landmarks.getOrNull(PoseLandmarkIndex.NOSE)
            ?.takeIf { it.visibility().orElse(0f) >= MIN_VISIBILITY }
            ?.y()

    /**
     * Dapatkan Y normalized paling bawah dari tumit atau ujung kaki.
     * Menggunakan titik terendah antara heel dan foot index
     * untuk mendapatkan estimasi posisi lantai yang akurat.
     */
    private fun getLowestFootY(landmarks: List<NormalizedLandmark>): Float? {
        val allFootLandmarks = HEEL_LANDMARKS + FOOT_LANDMARKS
        return allFootLandmarks.mapNotNull { idx ->
            landmarks.getOrNull(idx)
                ?.takeIf { it.visibility().orElse(0f) >= MIN_VISIBILITY }
                ?.y()
        }.maxOrNull()
    }

    private fun averageVisibleFootX(landmarks: List<NormalizedLandmark>): Float {
        val allFootLandmarks = HEEL_LANDMARKS + FOOT_LANDMARKS
        return allFootLandmarks.mapNotNull { idx ->
            landmarks.getOrNull(idx)
                ?.takeIf { it.visibility().orElse(0f) >= MIN_VISIBILITY }
                ?.x()
        }.average().takeIf { !it.isNaN() }?.toFloat() ?: 0.5f
    }

    /**
     * Cek apakah pose cukup valid untuk diestimasi.
     * Minimal: hidung dan salah satu tumit harus terlihat.
     */
    fun isPoseValid(landmarks: List<NormalizedLandmark>): Boolean {
        if (landmarks.size < 33) return false

        // Hidung harus terlihat
        val noseVisible = landmarks.getOrNull(PoseLandmarkIndex.NOSE)
            ?.visibility()?.orElse(0f)?.let { it >= MIN_VISIBILITY } == true

        // Minimal satu tumit harus terlihat
        val heelVisible = HEEL_LANDMARKS.any { idx ->
            landmarks.getOrNull(idx)
                ?.visibility()?.orElse(0f)?.let { it >= MIN_VISIBILITY } == true
        }

        return noseVisible && heelVisible
    }
}
