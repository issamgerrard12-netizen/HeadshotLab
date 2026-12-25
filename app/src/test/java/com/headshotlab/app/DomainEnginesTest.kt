package com.headshotlab.app

import com.headshotlab.app.domain.DragPhysicsEngine
import com.headshotlab.app.domain.DragTip
import com.headshotlab.app.domain.HitOutcome
import com.headshotlab.app.domain.HumanoidTarget
import com.headshotlab.app.domain.Playstyle
import com.headshotlab.app.domain.SensitivityCalculator
import com.headshotlab.app.domain.SensitivityInput
import com.headshotlab.app.domain.TouchMetricsCalculator
import com.headshotlab.app.domain.TouchSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainEnginesTest {

    @Test
    fun humanoidTarget_distinguishesHeadBodyAndMiss() {
        val target = HumanoidTarget(
            centerX = 500f,
            chestY = 600f,
            scale = 1.0f,
            baseUnitPx = 80f
        )

        assertEquals(HitOutcome.HEADSHOT, target.evaluateHit(target.headCenterX, target.headCenterY))
        assertEquals(HitOutcome.BODY, target.evaluateHit(target.centerX, target.chestY))
        assertEquals(HitOutcome.MISS, target.evaluateHit(100f, 100f))
    }

    @Test
    fun dragPhysics_straightUpwardDragYields90Degrees() {
        val angle = DragPhysicsEngine.calculateUpwardDragAngleDeg(dx = 0f, dy = -120f)
        assertEquals(90f, angle, 0.5f)
    }

    @Test
    fun dragPhysics_evaluateAttemptGivesOvershootTipWhenTooHigh() {
        val target = HumanoidTarget(500f, 600f, 1.0f, 80f)
        val feedback = DragPhysicsEngine.evaluateAttempt(
            target = target,
            aimX = 500f,
            aimY = target.headCenterY - target.headRadius * 3f,
            dragDx = 0f,
            dragDy = -260f,
            dragDurationMs = 140L
        )
        assertEquals(HitOutcome.MISS, feedback.outcome)
        assertEquals(DragTip.OVERSHOT_HIGH, feedback.tip)
    }

    @Test
    fun sensitivityCalculator_rushExceedsSniperGeneralAndStaysInBounds() {
        val rush = SensitivityCalculator.calculate(
            SensitivityInput(screenInches = 6.6f, dpi = 411, refreshRateHz = 90, ramGb = 6, playstyle = Playstyle.RUSH, fingerCount = 4)
        )
        val sniper = SensitivityCalculator.calculate(
            SensitivityInput(screenInches = 6.6f, dpi = 411, refreshRateHz = 90, ramGb = 6, playstyle = Playstyle.SNIPER, fingerCount = 2)
        )

        assertTrue(rush.general > sniper.general)
        assertTrue(sniper.sniperScope > rush.sniperScope)
        assertTrue(rush.general in 85..200)
        assertTrue(rush.fireButtonSize in 40..62)
    }

    @Test
    fun touchMetrics_straightSmoothSwipeScoresHigh() {
        val samples = (0..12).map { i ->
            TouchSample(
                x = 200f,
                y = 600f - i * 30f,
                timestampNanos = i * 8_333_333L // ~120Hz ثابت
            )
        }
        val report = TouchMetricsCalculator.analyzeVerticalDrag(samples)
        assertNotNull(report)
        assertTrue(report!!.smoothnessScore >= 90)
        assertTrue(report.straightnessScore >= 95)
        assertTrue(report.estimatedSamplingHz in 110..130)
    }
}
