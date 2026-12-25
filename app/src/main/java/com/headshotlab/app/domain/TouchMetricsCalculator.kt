package com.headshotlab.app.domain

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sqrt

data class TouchSample(
    val x: Float,
    val y: Float,
    val timestampNanos: Long
)

data class TouchDragReport(
    val durationMs: Float,
    val verticalDistancePx: Float,
    val sampleCount: Int,
    val estimatedSamplingHz: Int,
    val avgFrameDeltaMs: Float,
    val jitterMs: Float,
    val smoothnessScore: Int, // 0..100%
    val straightnessScore: Int // 0..100%
)

/**
 * محلل استجابة اللمس وسلاسة السحب العمودي بناءً على الطوابع الزمنية الحقيقية للأحداث.
 */
object TouchMetricsCalculator {

    fun analyzeVerticalDrag(samples: List<TouchSample>): TouchDragReport? {
        if (samples.size < 3) return null

        val first = samples.first()
        val last = samples.last()
        val durationMs = ((last.timestampNanos - first.timestampNanos) / 1_000_000f).coerceAtLeast(1f)
        val verticalDist = (first.y - last.y).coerceAtLeast(0f)

        val deltasMs = mutableListOf<Float>()
        for (i in 1 until samples.size) {
            val dt = (samples[i].timestampNanos - samples[i - 1].timestampNanos) / 1_000_000f
            if (dt > 0.1f) {
                deltasMs.add(dt)
            }
        }
        if (deltasMs.isEmpty()) return null

        val avgDeltaMs = deltasMs.average().toFloat()
        val variance = deltasMs.map { (it - avgDeltaMs).toDouble().pow(2) }.average()
        val jitterMs = sqrt(variance).toFloat()

        val samplingHz = (1000f / avgDeltaMs).toInt().coerceIn(30, 480)

        // حساب مدى استقامة المسار العمودي (انحراف X مقارنة بالمسافة العمودية)
        val totalPathLength = samples.zipWithNext { a, b -> hypot(b.x - a.x, b.y - a.y) }.sum()
        val maxHorizontalDrift = samples.maxOf { abs(it.x - first.x) }
        val straightRatio = if (verticalDist > 10f && totalPathLength > 10f) {
            val pathEfficiency = (verticalDist / totalPathLength).coerceIn(0f, 1f)
            val driftPenalty = (maxHorizontalDrift / (verticalDist * 0.9f)).coerceIn(0f, 0.7f)
            (pathEfficiency * (1f - driftPenalty * 0.55f)).coerceIn(0f, 1f)
        } else {
            0.2f
        }
        val straightnessScore = (straightRatio * 100f).toInt().coerceIn(0, 100)

        // حساب سلاسة الإطارات الزمنية (كلما قل التذبذب jitterMs زادت السلاسة)
        val timingSmoothness = (1f - (jitterMs / 18f).coerceIn(0f, 0.75f))
        val smoothnessScore = ((timingSmoothness * 0.6f + straightRatio * 0.4f) * 100f)
            .toInt()
            .coerceIn(0, 100)

        return TouchDragReport(
            durationMs = durationMs,
            verticalDistancePx = verticalDist,
            sampleCount = samples.size,
            estimatedSamplingHz = samplingHz,
            avgFrameDeltaMs = avgDeltaMs,
            jitterMs = jitterMs,
            smoothnessScore = smoothnessScore,
            straightnessScore = straightnessScore
        )
    }
}
