package com.stunting.app.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult

class PoseOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var results: PoseLandmarkerResult? = null
    var estimatedHeightCm: Float? = null

    private val pointPaint = Paint().apply {
        color = Color.parseColor("#00E5FF")
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val linePaint = Paint().apply {
        color = Color.parseColor("#76FF03")
        strokeWidth = 5f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val heightLinePaint = Paint().apply {
        color = Color.parseColor("#FF6D00")
        strokeWidth = 8f
        style = Paint.Style.STROKE
    }

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 52f
        isAntiAlias = true
        setShadowLayer(4f, 0f, 2f, Color.BLACK)
    }

    private val POSE_CONNECTIONS = listOf(
        Pair(PoseLandmarkIndex.LEFT_EAR, PoseLandmarkIndex.NOSE),
        Pair(PoseLandmarkIndex.NOSE, PoseLandmarkIndex.RIGHT_EAR),
        Pair(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.RIGHT_SHOULDER),
        Pair(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.LEFT_ELBOW),
        Pair(PoseLandmarkIndex.LEFT_ELBOW, PoseLandmarkIndex.LEFT_WRIST),
        Pair(PoseLandmarkIndex.RIGHT_SHOULDER, PoseLandmarkIndex.RIGHT_ELBOW),
        Pair(PoseLandmarkIndex.RIGHT_ELBOW, PoseLandmarkIndex.RIGHT_WRIST),
        Pair(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.LEFT_HIP),
        Pair(PoseLandmarkIndex.RIGHT_SHOULDER, PoseLandmarkIndex.RIGHT_HIP),
        Pair(PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.RIGHT_HIP),
        Pair(PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.LEFT_KNEE),
        Pair(PoseLandmarkIndex.LEFT_KNEE, PoseLandmarkIndex.LEFT_ANKLE),
        Pair(PoseLandmarkIndex.LEFT_ANKLE, PoseLandmarkIndex.LEFT_HEEL),
        Pair(PoseLandmarkIndex.LEFT_HEEL, PoseLandmarkIndex.LEFT_FOOT_INDEX),
        Pair(PoseLandmarkIndex.RIGHT_HIP, PoseLandmarkIndex.RIGHT_KNEE),
        Pair(PoseLandmarkIndex.RIGHT_KNEE, PoseLandmarkIndex.RIGHT_ANKLE),
        Pair(PoseLandmarkIndex.RIGHT_ANKLE, PoseLandmarkIndex.RIGHT_HEEL),
        Pair(PoseLandmarkIndex.RIGHT_HEEL, PoseLandmarkIndex.RIGHT_FOOT_INDEX)
    )

    fun setResults(
        poseLandmarkerResult: PoseLandmarkerResult,
        imageHeight: Int,
        imageWidth: Int
    ) {
        results = poseLandmarkerResult
        invalidate()
    }

    fun clearResults() {
        results = null
        estimatedHeightCm = null
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val result = results ?: return
        if (result.landmarks().isEmpty()) return
        val landmarks = result.landmarks()[0]

        // Gambar koneksi skeleton
        for ((startIdx, endIdx) in POSE_CONNECTIONS) {
            val start = landmarks.getOrNull(startIdx) ?: continue
            val end = landmarks.getOrNull(endIdx) ?: continue
            if (start.visibility().orElse(0f) < 0.4f) continue
            if (end.visibility().orElse(0f) < 0.4f) continue
            canvas.drawLine(
                mirrorX(start.x()) * width,
                start.y() * height,
                mirrorX(end.x()) * width,
                end.y() * height,
                linePaint
            )
        }

        // Gambar titik landmark
        for (lm in landmarks) {
            if (lm.visibility().orElse(0f) < 0.4f) continue
            canvas.drawCircle(mirrorX(lm.x()) * width, lm.y() * height, 8f, pointPaint)
        }

        // Gambar garis & label tinggi badan
        estimatedHeightCm?.let { h ->
            val headLm = landmarks.getOrNull(PoseLandmarkIndex.NOSE) ?: return@let
            val heelL  = landmarks.getOrNull(PoseLandmarkIndex.LEFT_HEEL)
            val heelR  = landmarks.getOrNull(PoseLandmarkIndex.RIGHT_HEEL)

            val heelLm = when {
                heelL == null && heelR == null -> return@let
                heelL == null -> heelR!!
                heelR == null -> heelL
                heelL.y() > heelR.y() -> heelL
                else -> heelR
            }

            val x = mirrorX(headLm.x()) * width - 40f
            canvas.drawLine(x, headLm.y() * height, x, heelLm.y() * height, heightLinePaint)
            canvas.drawText("%.1f cm".format(h), x + 12f, headLm.y() * height - 12f, textPaint)
        }
    }

    private fun mirrorX(x: Float): Float = x
}
