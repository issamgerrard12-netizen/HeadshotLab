package com.headshotlab.app.domain

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

enum class TrainingMode(val dbKey: String) {
    DRAG_SHOT("DRAG_SHOT"),
    REFLEX_GRID("REFLEX_GRID"),
    STRAFE_TRACKING("STRAFE_TRACKING");

    companion object {
        fun fromKey(key: String): TrainingMode =
            entries.firstOrNull { it.dbKey == key } ?: DRAG_SHOT
    }
}

enum class Difficulty(
    val dbKey: String,
    val targetScale: Float,
    val strafeSpeedNormPerSec: Float,
    val reflexLifetimeMs: Long,
    val reflexRadiusDp: Float,
    val dragGain: Float
) {
    EASY(
        dbKey = "EASY",
        targetScale = 1.18f,
        strafeSpeedNormPerSec = 0.24f,
        reflexLifetimeMs = 1750L,
        reflexRadiusDp = 34f,
        dragGain = 1.15f
    ),
    MEDIUM(
        dbKey = "MEDIUM",
        targetScale = 1.0f,
        strafeSpeedNormPerSec = 0.38f,
        reflexLifetimeMs = 1250L,
        reflexRadiusDp = 27f,
        dragGain = 1.05f
    ),
    PRO(
        dbKey = "PRO",
        targetScale = 0.80f,
        strafeSpeedNormPerSec = 0.56f,
        reflexLifetimeMs = 850L,
        reflexRadiusDp = 21f,
        dragGain = 0.95f
    );

    companion object {
        fun fromKey(key: String): Difficulty =
            entries.firstOrNull { it.dbKey == key } ?: MEDIUM
    }
}

enum class SessionDuration(val seconds: Int) {
    SEC_30(30),
    SEC_60(60),
    FREE(0)
}

enum class HitOutcome {
    HEADSHOT,
    BODY,
    MISS
}

enum class DragTip {
    PERFECT_HEADSHOT,
    DRAG_HIGHER,
    OVERSHOT_HIGH,
    STRAIGHTEN_ANGLE,
    DRAG_FASTER
}

data class DragShotFeedback(
    val outcome: HitOutcome,
    val dragDurationMs: Long,
    val dragAngleDeg: Float, // 90° = سحب عمودي مثالي للأعلى
    val dragDistancePx: Float,
    val tip: DragTip
)

/**
 * تمثيل هندسي لهدف بشري مبسط بمناطق إصابة منفصلة (الرأس مقابل الجسم).
 */
data class HumanoidTarget(
    val centerX: Float,
    val chestY: Float,
    val scale: Float,
    val baseUnitPx: Float
) {
    val headRadius: Float get() = baseUnitPx * 0.44f * scale
    val headCenterX: Float get() = centerX
    val headCenterY: Float get() = chestY - baseUnitPx * 1.12f * scale

    val bodyHalfWidth: Float get() = baseUnitPx * 0.64f * scale
    val bodyTop: Float get() = headCenterY + headRadius * 1.05f
    val bodyBottom: Float get() = chestY + baseUnitPx * 1.15f * scale

    val legBottom: Float get() = bodyBottom + baseUnitPx * 1.10f * scale

    /**
     * التحقق الدقيق من منطقة الإصابة (الأولوية للرأس ثم الجسم وإلا فائت).
     */
    fun evaluateHit(shotX: Float, shotY: Float): HitOutcome {
        val distToHead = hypot(shotX - headCenterX, shotY - headCenterY)
        // هامش طفيف لمركز المؤشر لجعل الإحساس واقعياً وسلساً
        if (distToHead <= headRadius * 1.08f) {
            return HitOutcome.HEADSHOT
        }
        val inBodyX = shotX in (centerX - bodyHalfWidth)..(centerX + bodyHalfWidth)
        val inBodyY = shotY in bodyTop..bodyBottom
        if (inBodyX && inBodyY) {
            return HitOutcome.BODY
        }
        return HitOutcome.MISS
    }
}

/**
 * محرك فيزياء السحب للهيد شوت (Drag-Shot Physics).
 * يحاكي سحب زر الإطلاق للأعلى من مستوى الصدر نحو الرأس ويحسب الزاوية والسرعة.
 */
object DragPhysicsEngine {

    /**
     * يحسب زاوية السحب بالدرجات حيث 90° تعني سحباً عمودياً تماماً للأعلى،
     * و0° لليمين و180° لليسار (والسحب للأسفل يعطي قيماً سالبة).
     */
    fun calculateUpwardDragAngleDeg(dx: Float, dy: Float): Float {
        if (hypot(dx, dy) < 1f) return 0f
        // على الشاشة: السحب للأعلى يعني dy < 0، لذا نعكس إشارة dy
        val angleRad = atan2(-dy.toDouble(), dx.toDouble())
        return Math.toDegrees(angleRad).toFloat()
    }

    /**
     * يحسب الموقع الجديد للمؤشر بعد سحب زر الإطلاق، مع تأثير طفيف للسرعة
     * لمحاكاة سحب الـ Drag Shot في ألعاب التصويب على الجوال.
     */
    fun computeAimPosition(
        startAimX: Float,
        startAimY: Float,
        dragDx: Float,
        dragDy: Float,
        dragDurationMs: Long,
        dragGain: Float
    ): Pair<Float, Float> {
        val safeDuration = dragDurationMs.coerceAtLeast(16L)
        val distance = hypot(dragDx, dragDy)
        val speedPxPerMs = distance / safeDuration.toFloat()
        // السحب السريع يعطي استجابة أعلى قليلاً مثل تسارع اللمس الحقيقي
        val speedBoost = (1f + (speedPxPerMs * 0.22f).coerceIn(0f, 0.45f))
        val effectiveGain = dragGain * speedBoost
        val aimX = startAimX + dragDx * (effectiveGain * 0.72f)
        val aimY = startAimY + dragDy * effectiveGain
        return aimX to aimY
    }

    /**
     * يقيّم المحاولة ويعطي نصيحة تدريبية فورية دقيقة لتحسين الذاكرة العضلية.
     */
    fun evaluateAttempt(
        target: HumanoidTarget,
        aimX: Float,
        aimY: Float,
        dragDx: Float,
        dragDy: Float,
        dragDurationMs: Long
    ): DragShotFeedback {
        val outcome = target.evaluateHit(aimX, aimY)
        val angleDeg = calculateUpwardDragAngleDeg(dragDx, dragDy)
        val distancePx = hypot(dragDx, dragDy)

        val tip = when {
            outcome == HitOutcome.HEADSHOT -> DragTip.PERFECT_HEADSHOT
            aimY < target.headCenterY - target.headRadius -> DragTip.OVERSHOT_HIGH
            abs(aimX - target.headCenterX) > target.headRadius * 1.4f -> DragTip.STRAIGHTEN_ANGLE
            dragDurationMs > 340L -> DragTip.DRAG_FASTER
            else -> DragTip.DRAG_HIGHER
        }

        return DragShotFeedback(
            outcome = outcome,
            dragDurationMs = dragDurationMs.coerceAtLeast(1L),
            dragAngleDeg = angleDeg,
            dragDistancePx = distancePx,
            tip = tip
        )
    }
}
