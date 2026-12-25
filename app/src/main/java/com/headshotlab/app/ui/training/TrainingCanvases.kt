package com.headshotlab.app.ui.training

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.headshotlab.app.data.local.FireButtonConfig
import com.headshotlab.app.domain.Difficulty
import com.headshotlab.app.domain.DragPhysicsEngine
import com.headshotlab.app.domain.DragShotFeedback
import com.headshotlab.app.domain.DragTip
import com.headshotlab.app.domain.HapticsHelper
import com.headshotlab.app.domain.HitOutcome
import com.headshotlab.app.domain.HumanoidTarget
import com.headshotlab.app.ui.theme.GamingColors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class HitBurstEffect(
    val x: Float,
    val y: Float,
    val outcome: HitOutcome,
    val createdAtMs: Long
)

private data class ReflexTarget(
    val id: Long,
    val x: Float,
    val y: Float,
    val radiusPx: Float,
    val spawnedAtMs: Long,
    val lifetimeMs: Long
)

/**
 * ساحة تدريب السحب للهيد شوت (Drag-Shot Trainer) بـ 60FPS+
 * تدعم تخصيص حجم وموقع زر الإطلاق الوهمي وتحسب السرعة والزاوية ودقة الإصابة فوراً.
 */
@Composable
fun DragShotArenaCanvas(
    difficulty: Difficulty,
    isRunning: Boolean,
    isEditingButton: Boolean,
    fireButtonConfig: FireButtonConfig,
    hapticsEnabled: Boolean,
    onUpdateFireButton: (FireButtonConfig) -> Unit,
    onShotEvaluated: (DragShotFeedback) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val currentRunning by rememberUpdatedState(isRunning)
    val currentEditing by rememberUpdatedState(isEditingButton)
    val currentConfig by rememberUpdatedState(fireButtonConfig)
    val currentDifficulty by rememberUpdatedState(difficulty)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var targetNormX by remember { mutableFloatStateOf(0.45f) }
    var targetNormY by remember { mutableFloatStateOf(0.42f) }

    var isDraggingFire by remember { mutableStateOf(false) }
    var dragStartOffset by remember { mutableStateOf(Offset.Zero) }
    var dragCurrentOffset by remember { mutableStateOf(Offset.Zero) }
    var dragStartTimeMs by remember { mutableLongStateOf(0L) }
    var crosshairOffset by remember { mutableStateOf(Offset.Zero) }

    val hitEffects = remember { mutableStateListOf<HitBurstEffect>() }
    var frameNowMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }

    // حلقة رسم 60FPS+ لتحديث التأثيرات البصرية بسلاسة
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos {
                val now = SystemClock.uptimeMillis()
                frameNowMs = now
                hitEffects.removeAll { now - it.createdAtMs > 520L }
            }
        }
    }

    val baseUnitPx = remember(canvasSize) {
        (minOf(canvasSize.width, canvasSize.height) * 0.115f).coerceAtLeast(36f)
    }

    val target = remember(canvasSize, targetNormX, targetNormY, difficulty, baseUnitPx) {
        HumanoidTarget(
            centerX = canvasSize.width * targetNormX,
            chestY = canvasSize.height * targetNormY,
            scale = difficulty.targetScale,
            baseUnitPx = baseUnitPx
        )
    }

    // إعادة تمركز المؤشر على صدر الهدف عند ظهور هدف جديد أو بدء الجلسة
    LaunchedEffect(target.centerX, target.chestY, isRunning) {
        if (!isDraggingFire) {
            crosshairOffset = Offset(target.centerX, target.chestY)
        }
    }

    val fireRadiusPx = with(density) { (fireButtonConfig.sizeDp / 2f).dp.toPx() }
    val fireCenter = Offset(
        x = canvasSize.width * fireButtonConfig.normalizedX,
        y = canvasSize.height * fireButtonConfig.normalizedY
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GamingColors.Background)
            .border(1.dp, GamingColors.Border, RoundedCornerShape(16.dp))
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val cfg = currentConfig
                    val btnCenter = Offset(w * cfg.normalizedX, h * cfg.normalizedY)
                    val btnRadius = with(density) { (cfg.sizeDp / 2f).dp.toPx() }
                    val distToBtn = hypot(down.position.x - btnCenter.x, down.position.y - btnCenter.y)

                    if (currentEditing) {
                        if (distToBtn <= btnRadius * 1.45f) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                change.consume()
                                onUpdateFireButton(
                                    currentConfig.copy(
                                        normalizedX = (change.position.x / w).coerceIn(0.12f, 0.88f),
                                        normalizedY = (change.position.y / h).coerceIn(0.35f, 0.88f)
                                    )
                                )
                            }
                        }
                        return@awaitEachGesture
                    }

                    if (!currentRunning) return@awaitEachGesture

                    // التفاعل مع زر الإطلاق الوهمي لتنفيذ سحب الهيد شوت للأعلى
                    if (distToBtn <= btnRadius * 1.38f) {
                        isDraggingFire = true
                        dragStartOffset = down.position
                        dragCurrentOffset = down.position
                        dragStartTimeMs = SystemClock.uptimeMillis()

                        val currentTarget = HumanoidTarget(
                            centerX = w * targetNormX,
                            chestY = h * targetNormY,
                            scale = currentDifficulty.targetScale,
                            baseUnitPx = (minOf(w, h) * 0.115f).coerceAtLeast(36f)
                        )
                        val startAim = Offset(currentTarget.centerX, currentTarget.chestY)
                        crosshairOffset = startAim

                        var latestPos = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            latestPos = change.position
                            dragCurrentOffset = latestPos
                            val elapsedMs = (SystemClock.uptimeMillis() - dragStartTimeMs).coerceAtLeast(16L)
                            val (aimX, aimY) = DragPhysicsEngine.computeAimPosition(
                                startAimX = startAim.x,
                                startAimY = startAim.y,
                                dragDx = latestPos.x - dragStartOffset.x,
                                dragDy = latestPos.y - dragStartOffset.y,
                                dragDurationMs = elapsedMs,
                                dragGain = currentDifficulty.dragGain
                            )
                            crosshairOffset = Offset(aimX.coerceIn(20f, w - 20f), aimY.coerceIn(20f, h - 20f))
                            change.consume()
                            if (!change.pressed) break
                        }

                        val totalDurationMs = (SystemClock.uptimeMillis() - dragStartTimeMs).coerceAtLeast(16L)
                        val dx = latestPos.x - dragStartOffset.x
                        val dy = latestPos.y - dragStartOffset.y
                        val feedback = DragPhysicsEngine.evaluateAttempt(
                            target = currentTarget,
                            aimX = crosshairOffset.x,
                            aimY = crosshairOffset.y,
                            dragDx = dx,
                            dragDy = dy,
                            dragDurationMs = totalDurationMs
                        )

                        hitEffects.add(
                            HitBurstEffect(
                                x = crosshairOffset.x,
                                y = crosshairOffset.y,
                                outcome = feedback.outcome,
                                createdAtMs = SystemClock.uptimeMillis()
                            )
                        )
                        when (feedback.outcome) {
                            HitOutcome.HEADSHOT -> HapticsHelper.triggerHeadshotPulse(context, currentHaptics)
                            HitOutcome.BODY -> HapticsHelper.triggerLightTick(context, currentHaptics)
                            HitOutcome.MISS -> Unit
                        }
                        onShotEvaluated(feedback)

                        isDraggingFire = false
                        // تحريك الهدف لموقع جديد لتعزيز الذاكرة العضلية من زوايا متعددة
                        targetNormX = Random.nextFloat() * 0.48f + 0.20f
                        targetNormY = Random.nextFloat() * 0.16f + 0.34f
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTacticalArenaGrid()
            if (size.width > 0f && size.height > 0f) {
                drawHumanoidTarget(target, highlightHead = true)

                // خط مسار السحب الفعلي للمؤشر أثناء الإطلاق
                if (isDraggingFire) {
                    drawLine(
                        color = GamingColors.AccentCyan.copy(alpha = 0.65f),
                        start = Offset(target.centerX, target.chestY),
                        end = crosshairOffset,
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                    // مسار إصبع اللاعب فوق زر الإطلاق
                    drawLine(
                        color = GamingColors.HeadshotOrange.copy(alpha = 0.8f),
                        start = dragStartOffset,
                        end = dragCurrentOffset,
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }

                // رسم المؤشر (Crosshair)
                val aimOnHead = target.evaluateHit(crosshairOffset.x, crosshairOffset.y) == HitOutcome.HEADSHOT
                drawCrosshair(
                    center = crosshairOffset,
                    color = if (aimOnHead) GamingColors.HeadshotRed else GamingColors.TextPrimary
                )

                // تأثيرات انفجار الإصابة
                hitEffects.forEach { effect ->
                    drawHitBurst(effect, frameNowMs)
                }

                // رسم زر الإطلاق الوهمي القابل للتخصيص
                drawVirtualFireButton(
                    center = fireCenter,
                    radius = fireRadiusPx,
                    isPressed = isDraggingFire,
                    isEditing = isEditingButton
                )
            }
        }
    }
}

/**
 * وضع رد الفعل (Reflex / Tap Grid) بـ 60FPS+
 * تظهر أهداف عشوائية بحلقة زمنية متقلصة لاختبار سرعة النقر والدقة.
 */
@Composable
fun ReflexGridArenaCanvas(
    difficulty: Difficulty,
    isRunning: Boolean,
    hapticsEnabled: Boolean,
    onShotEvaluated: (DragShotFeedback) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val currentRunning by rememberUpdatedState(isRunning)
    val currentDifficulty by rememberUpdatedState(difficulty)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var activeTarget by remember { mutableStateOf<ReflexTarget?>(null) }
    var nextTargetId by remember { mutableLongStateOf(1L) }
    val hitEffects = remember { mutableStateListOf<HitBurstEffect>() }
    var frameNowMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }

    fun spawnNextTarget(w: Float, h: Float, diff: Difficulty): ReflexTarget {
        val radiusPx = with(density) { diff.reflexRadiusDp.dp.toPx() }
        val pad = radiusPx + 24f
        val x = if (w > pad * 2) Random.nextFloat() * (w - pad * 2) + pad else w / 2f
        val y = if (h > pad * 2) Random.nextFloat() * (h - pad * 2) + pad else h / 2f
        return ReflexTarget(
            id = nextTargetId++,
            x = x,
            y = y,
            radiusPx = radiusPx,
            spawnedAtMs = SystemClock.uptimeMillis(),
            lifetimeMs = diff.reflexLifetimeMs
        )
    }

    LaunchedEffect(isRunning, difficulty, canvasSize) {
        if (!isRunning || canvasSize.width == 0 || canvasSize.height == 0) {
            activeTarget = null
            return@LaunchedEffect
        }
        activeTarget = spawnNextTarget(canvasSize.width.toFloat(), canvasSize.height.toFloat(), difficulty)

        while (currentRunning) {
            withFrameNanos {
                val now = SystemClock.uptimeMillis()
                frameNowMs = now
                hitEffects.removeAll { now - it.createdAtMs > 460L }

                val current = activeTarget
                if (current != null && now - current.spawnedAtMs >= current.lifetimeMs) {
                    // انتهى وقت الهدف دون نقره -> يُحسب كـ Miss
                    hitEffects.add(HitBurstEffect(current.x, current.y, HitOutcome.MISS, now))
                    onShotEvaluated(
                        DragShotFeedback(
                            outcome = HitOutcome.MISS,
                            dragDurationMs = current.lifetimeMs,
                            dragAngleDeg = 0f,
                            dragDistancePx = 0f,
                            tip = DragTip.DRAG_FASTER
                        )
                    )
                    activeTarget = spawnNextTarget(
                        canvasSize.width.toFloat(),
                        canvasSize.height.toFloat(),
                        currentDifficulty
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GamingColors.Background)
            .border(1.dp, GamingColors.Border, RoundedCornerShape(16.dp))
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!currentRunning) return@awaitEachGesture
                    down.consume()

                    val now = SystemClock.uptimeMillis()
                    val target = activeTarget ?: return@awaitEachGesture
                    val dist = hypot(down.position.x - target.x, down.position.y - target.y)
                    val reactionMs = (now - target.spawnedAtMs).coerceAtLeast(1L)

                    val outcome = when {
                        dist <= target.radiusPx * 0.52f -> HitOutcome.HEADSHOT
                        dist <= target.radiusPx * 1.08f -> HitOutcome.BODY
                        else -> HitOutcome.MISS
                    }

                    hitEffects.add(HitBurstEffect(down.position.x, down.position.y, outcome, now))
                    when (outcome) {
                        HitOutcome.HEADSHOT -> HapticsHelper.triggerHeadshotPulse(context, currentHaptics)
                        HitOutcome.BODY -> HapticsHelper.triggerLightTick(context, currentHaptics)
                        HitOutcome.MISS -> Unit
                    }

                    onShotEvaluated(
                        DragShotFeedback(
                            outcome = outcome,
                            dragDurationMs = reactionMs,
                            dragAngleDeg = 90f,
                            dragDistancePx = 0f,
                            tip = if (outcome == HitOutcome.HEADSHOT) DragTip.PERFECT_HEADSHOT else DragTip.DRAG_FASTER
                        )
                    )

                    if (outcome != HitOutcome.MISS) {
                        activeTarget = spawnNextTarget(
                            size.width.toFloat(),
                            size.height.toFloat(),
                            currentDifficulty
                        )
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTacticalArenaGrid()
            val target = activeTarget
            if (target != null && isRunning) {
                val progress = ((frameNowMs - target.spawnedAtMs).toFloat() / target.lifetimeMs)
                    .coerceIn(0f, 1f)
                val remainingRatio = 1f - progress

                // حلقة العد التنازلي المتقلصة حول الهدف
                drawCircle(
                    color = GamingColors.AccentCyan.copy(alpha = 0.7f),
                    radius = target.radiusPx * (1f + remainingRatio * 0.45f),
                    center = Offset(target.x, target.y),
                    style = Stroke(width = 3.5f)
                )
                // دائرة الجسم الخارجية
                drawCircle(
                    color = GamingColors.HeadshotOrange.copy(alpha = 0.28f),
                    radius = target.radiusPx,
                    center = Offset(target.x, target.y)
                )
                drawCircle(
                    color = GamingColors.HeadshotOrange,
                    radius = target.radiusPx,
                    center = Offset(target.x, target.y),
                    style = Stroke(width = 3f)
                )
                // مركز الرأس الأحمر الداخلي (Bullseye)
                drawCircle(
                    color = GamingColors.HeadshotRed,
                    radius = target.radiusPx * 0.48f,
                    center = Offset(target.x, target.y)
                )
                drawCircle(
                    color = Color.White,
                    radius = 4f,
                    center = Offset(target.x, target.y)
                )
            }

            hitEffects.forEach { effect ->
                drawHitBurst(effect, frameNowMs)
            }
        }
    }
}

/**
 * وضع تتبع الهدف المتحرك (Strafe Tracking) بـ 60FPS+
 * هدف بشري يتحرك يميناً ويساراً؛ يمكن تتبعه باللمس في الساحة ثم سحب زر الإطلاق للأعلى لإصابة الرأس.
 */
@Composable
fun StrafeTrackingArenaCanvas(
    difficulty: Difficulty,
    isRunning: Boolean,
    fireButtonConfig: FireButtonConfig,
    hapticsEnabled: Boolean,
    onTrackingSample: (Boolean) -> Unit,
    onShotEvaluated: (DragShotFeedback) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val currentRunning by rememberUpdatedState(isRunning)
    val currentDifficulty by rememberUpdatedState(difficulty)
    val currentConfig by rememberUpdatedState(fireButtonConfig)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var targetNormX by remember { mutableFloatStateOf(0.50f) }
    var targetDirection by remember { mutableFloatStateOf(1f) }
    var directionFlipCooldown by remember { mutableFloatStateOf(1.2f) }

    var crosshairOffset by remember { mutableStateOf(Offset.Zero) }
    var hasUserPositionedCrosshair by remember { mutableStateOf(false) }
    var isDraggingFire by remember { mutableStateOf(false) }
    var fireDragStart by remember { mutableStateOf(Offset.Zero) }
    var fireDragCurrent by remember { mutableStateOf(Offset.Zero) }

    val hitEffects = remember { mutableStateListOf<HitBurstEffect>() }
    var frameNowMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }

    val baseUnitPx = remember(canvasSize) {
        (minOf(canvasSize.width, canvasSize.height) * 0.105f).coerceAtLeast(34f)
    }

    val target = HumanoidTarget(
        centerX = canvasSize.width * targetNormX,
        chestY = canvasSize.height * 0.40f,
        scale = difficulty.targetScale,
        baseUnitPx = baseUnitPx
    )

    // حلقة حركة الهدف السلسة بـ 60FPS+ وحساب دقة التتبع اللحظية
    LaunchedEffect(isRunning, difficulty, canvasSize) {
        if (canvasSize.width == 0 || canvasSize.height == 0) return@LaunchedEffect
        if (!hasUserPositionedCrosshair) {
            crosshairOffset = Offset(canvasSize.width * 0.5f, canvasSize.height * 0.40f)
        }
        if (!isRunning) return@LaunchedEffect

        var lastNanos = 0L
        while (currentRunning) {
            withFrameNanos { nanos ->
                val dtSec = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                val now = SystemClock.uptimeMillis()
                frameNowMs = now
                hitEffects.removeAll { now - it.createdAtMs > 500L }

                val speed = currentDifficulty.strafeSpeedNormPerSec
                // تغييرات اتجاه عشوائية تحاكي حركة اللاعبين الحقيقيين (Strafing)
                directionFlipCooldown -= dtSec
                if (directionFlipCooldown <= 0f) {
                    if (Random.nextFloat() < 0.45f) targetDirection *= -1f
                    directionFlipCooldown = Random.nextFloat() * 1.1f + 0.55f
                }

                var nextX = targetNormX + targetDirection * speed * dtSec
                if (nextX > 0.78f) {
                    nextX = 0.78f
                    targetDirection = -1f
                } else if (nextX < 0.16f) {
                    nextX = 0.16f
                    targetDirection = 1f
                }
                targetNormX = nextX

                val liveTarget = HumanoidTarget(
                    centerX = canvasSize.width * targetNormX,
                    chestY = canvasSize.height * 0.40f,
                    scale = currentDifficulty.targetScale,
                    baseUnitPx = (minOf(canvasSize.width, canvasSize.height) * 0.105f).coerceAtLeast(34f)
                )
                val outcomeNow = liveTarget.evaluateHit(crosshairOffset.x, crosshairOffset.y)
                onTrackingSample(outcomeNow != HitOutcome.MISS)
            }
        }
    }

    val fireRadiusPx = with(density) { (fireButtonConfig.sizeDp / 2f).dp.toPx() }
    val fireCenter = Offset(
        x = canvasSize.width * fireButtonConfig.normalizedX,
        y = canvasSize.height * fireButtonConfig.normalizedY
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GamingColors.Background)
            .border(1.dp, GamingColors.Border, RoundedCornerShape(16.dp))
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                // يدعم اللمس المتعدد: إصبع لتتبع الهدف + إصبع لزر الإطلاق وسحب الهيد شوت
                var trackPointerId: PointerId? = null
                var trackLastPos = Offset.Zero

                var firePointerId: PointerId? = null
                var fireStartTimeMs = 0L
                var fireStartAim = Offset.Zero

                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (!currentRunning) {
                            trackPointerId = null
                            firePointerId = null
                            isDraggingFire = false
                            continue
                        }

                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val cfg = currentConfig
                        val btnCenter = Offset(w * cfg.normalizedX, h * cfg.normalizedY)
                        val btnRadius = with(density) { (cfg.sizeDp / 2f).dp.toPx() }

                        for (change in event.changes) {
                            if (change.pressed && !change.previousPressed) {
                                val distToFire = hypot(change.position.x - btnCenter.x, change.position.y - btnCenter.y)
                                if (distToFire <= btnRadius * 1.4f && firePointerId == null) {
                                    firePointerId = change.id
                                    isDraggingFire = true
                                    fireDragStart = change.position
                                    fireDragCurrent = change.position
                                    fireStartTimeMs = SystemClock.uptimeMillis()
                                    fireStartAim = crosshairOffset
                                    change.consume()
                                } else if (trackPointerId == null) {
                                    trackPointerId = change.id
                                    trackLastPos = change.position
                                    hasUserPositionedCrosshair = true
                                    change.consume()
                                }
                            } else if (change.pressed) {
                                if (change.id == trackPointerId) {
                                    val delta = change.position - trackLastPos
                                    trackLastPos = change.position
                                    crosshairOffset = Offset(
                                        (crosshairOffset.x + delta.x * 1.15f).coerceIn(20f, w - 20f),
                                        (crosshairOffset.y + delta.y * 1.15f).coerceIn(20f, h - 20f)
                                    )
                                    if (firePointerId != null) {
                                        fireStartAim = Offset(
                                            (fireStartAim.x + delta.x * 1.15f).coerceIn(20f, w - 20f),
                                            (fireStartAim.y + delta.y * 1.15f).coerceIn(20f, h - 20f)
                                        )
                                    }
                                    change.consume()
                                } else if (change.id == firePointerId) {
                                    fireDragCurrent = change.position
                                    val elapsed = (SystemClock.uptimeMillis() - fireStartTimeMs).coerceAtLeast(16L)
                                    val (aimX, aimY) = DragPhysicsEngine.computeAimPosition(
                                        startAimX = fireStartAim.x,
                                        startAimY = fireStartAim.y,
                                        dragDx = change.position.x - fireDragStart.x,
                                        dragDy = change.position.y - fireDragStart.y,
                                        dragDurationMs = elapsed,
                                        dragGain = currentDifficulty.dragGain
                                    )
                                    crosshairOffset = Offset(aimX.coerceIn(20f, w - 20f), aimY.coerceIn(20f, h - 20f))
                                    change.consume()
                                }
                            } else if (!change.pressed && change.previousPressed) {
                                if (change.id == trackPointerId) {
                                    trackPointerId = null
                                } else if (change.id == firePointerId) {
                                    val totalMs = (SystemClock.uptimeMillis() - fireStartTimeMs).coerceAtLeast(16L)
                                    val liveTarget = HumanoidTarget(
                                        centerX = w * targetNormX,
                                        chestY = h * 0.40f,
                                        scale = currentDifficulty.targetScale,
                                        baseUnitPx = (minOf(w, h) * 0.105f).coerceAtLeast(34f)
                                    )
                                    val feedback = DragPhysicsEngine.evaluateAttempt(
                                        target = liveTarget,
                                        aimX = crosshairOffset.x,
                                        aimY = crosshairOffset.y,
                                        dragDx = change.position.x - fireDragStart.x,
                                        dragDy = change.position.y - fireDragStart.y,
                                        dragDurationMs = totalMs
                                    )
                                    hitEffects.add(
                                        HitBurstEffect(
                                            x = crosshairOffset.x,
                                            y = crosshairOffset.y,
                                            outcome = feedback.outcome,
                                            createdAtMs = SystemClock.uptimeMillis()
                                        )
                                    )
                                    when (feedback.outcome) {
                                        HitOutcome.HEADSHOT -> HapticsHelper.triggerHeadshotPulse(context, currentHaptics)
                                        HitOutcome.BODY -> HapticsHelper.triggerLightTick(context, currentHaptics)
                                        HitOutcome.MISS -> Unit
                                    }
                                    onShotEvaluated(feedback)

                                    // إرجاع المؤشر لمستوى الصدر بعد الطلقة لسهولة التتبع المستمر
                                    crosshairOffset = Offset(crosshairOffset.x, h * 0.40f)
                                    firePointerId = null
                                    isDraggingFire = false
                                    change.consume()
                                }
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTacticalArenaGrid()
            if (size.width > 0f && size.height > 0f) {
                // خط مسار الحركة الأفقية للهدف
                drawLine(
                    color = GamingColors.Border.copy(alpha = 0.7f),
                    start = Offset(size.width * 0.14f, target.legBottom + 10f),
                    end = Offset(size.width * 0.80f, target.legBottom + 10f),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                )

                val onTarget = target.evaluateHit(crosshairOffset.x, crosshairOffset.y)
                drawHumanoidTarget(target, highlightHead = true)

                if (isDraggingFire) {
                    drawLine(
                        color = GamingColors.HeadshotOrange.copy(alpha = 0.85f),
                        start = fireDragStart,
                        end = fireDragCurrent,
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }

                val aimColor = when (onTarget) {
                    HitOutcome.HEADSHOT -> GamingColors.HeadshotRed
                    HitOutcome.BODY -> GamingColors.PositiveGreen
                    HitOutcome.MISS -> GamingColors.AccentCyan
                }
                drawCrosshair(center = crosshairOffset, color = aimColor)

                hitEffects.forEach { effect ->
                    drawHitBurst(effect, frameNowMs)
                }

                drawVirtualFireButton(
                    center = fireCenter,
                    radius = fireRadiusPx,
                    isPressed = isDraggingFire,
                    isEditing = false
                )
            }
        }
    }
}

// ======================= دوال الرسم المشتركة (60FPS Canvas) =======================

private fun DrawScope.drawTacticalArenaGrid() {
    val gridStep = 48f
    val lineColor = GamingColors.SurfaceElevated.copy(alpha = 0.55f)
    var x = gridStep
    while (x < size.width) {
        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += gridStep
    }
    var y = gridStep
    while (y < size.height) {
        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += gridStep
    }
    // خط الأفق الخفيف
    drawLine(
        color = GamingColors.Border.copy(alpha = 0.5f),
        start = Offset(0f, size.height * 0.58f),
        end = Offset(size.width, size.height * 0.58f),
        strokeWidth = 1.5f
    )
}

private fun DrawScope.drawHumanoidTarget(target: HumanoidTarget, highlightHead: Boolean) {
    // الساقان (Silhouette)
    val legWidth = target.bodyHalfWidth * 0.42f
    val legTop = target.bodyBottom - 4f
    val legHeight = target.legBottom - legTop
    drawRoundRect(
        color = Color(0xFF283242),
        topLeft = Offset(target.centerX - target.bodyHalfWidth * 0.78f, legTop),
        size = Size(legWidth, legHeight),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0xFF283242),
        topLeft = Offset(target.centerX + target.bodyHalfWidth * 0.36f, legTop),
        size = Size(legWidth, legHeight),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // الجذع / الجسم (Body Hitbox)
    val bodyTopLeft = Offset(target.centerX - target.bodyHalfWidth, target.bodyTop)
    val bodySize = Size(target.bodyHalfWidth * 2f, target.bodyBottom - target.bodyTop)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF344256), Color(0xFF242E3D)),
            startY = target.bodyTop,
            endY = target.bodyBottom
        ),
        topLeft = bodyTopLeft,
        size = bodySize,
        cornerRadius = CornerRadius(16f, 16f)
    )
    drawRoundRect(
        color = GamingColors.AccentCyan.copy(alpha = 0.55f),
        topLeft = bodyTopLeft,
        size = bodySize,
        cornerRadius = CornerRadius(16f, 16f),
        style = Stroke(width = 2.5f)
    )
    // نقطة تمركز الصدر الافتراضية
    drawCircle(
        color = GamingColors.TextSecondary.copy(alpha = 0.6f),
        radius = 5f,
        center = Offset(target.centerX, target.chestY)
    )

    // منطقة الرأس (Head Hitbox) بلون أحمر/برتقالي عالي التباين
    val headCenter = Offset(target.headCenterX, target.headCenterY)
    if (highlightHead) {
        drawCircle(
            color = GamingColors.HeadshotRed.copy(alpha = 0.22f),
            radius = target.headRadius * 1.45f,
            center = headCenter
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GamingColors.HeadshotOrange, GamingColors.HeadshotRed),
            center = headCenter,
            radius = target.headRadius
        ),
        radius = target.headRadius,
        center = headCenter
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = target.headRadius,
        center = headCenter,
        style = Stroke(width = 2.2f)
    )
    // نقطة منتصف الرأس الدقيقة
    drawCircle(
        color = Color.White,
        radius = 3.5f,
        center = headCenter
    )
}

private fun DrawScope.drawCrosshair(center: Offset, color: Color) {
    val gap = 7f
    val arm = 14f
    drawCircle(
        color = color.copy(alpha = 0.35f),
        radius = 18f,
        center = center,
        style = Stroke(width = 1.8f)
    )
    drawLine(color, Offset(center.x - gap - arm, center.y), Offset(center.x - gap, center.y), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x + gap, center.y), Offset(center.x + gap + arm, center.y), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x, center.y - gap - arm), Offset(center.x, center.y - gap), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x, center.y + gap), Offset(center.x, center.y + gap + arm), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawCircle(color = color, radius = 3f, center = center)
}

private fun DrawScope.drawVirtualFireButton(
    center: Offset,
    radius: Float,
    isPressed: Boolean,
    isEditing: Boolean
) {
    val ringColor = when {
        isEditing -> GamingColors.AccentCyan
        isPressed -> GamingColors.HeadshotRed
        else -> GamingColors.HeadshotOrange
    }
    // هالة خارجية
    drawCircle(
        color = ringColor.copy(alpha = if (isPressed) 0.34f else 0.18f),
        radius = radius * 1.18f,
        center = center
    )
    // جسم زر الإطلاق
    drawCircle(
        color = GamingColors.SurfaceElevated.copy(alpha = 0.92f),
        radius = radius,
        center = center
    )
    drawCircle(
        color = ringColor,
        radius = radius,
        center = center,
        style = Stroke(width = if (isEditing) 4f else 3.2f)
    )
    // سهم صغير للأعلى يذكّر بحركة السحب
    val arrowTop = Offset(center.x, center.y - radius * 0.44f)
    val arrowBottom = Offset(center.x, center.y + radius * 0.36f)
    drawLine(
        color = ringColor,
        start = arrowBottom,
        end = arrowTop,
        strokeWidth = 4f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = ringColor,
        start = arrowTop,
        end = Offset(center.x - radius * 0.24f, center.y - radius * 0.16f),
        strokeWidth = 4f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = ringColor,
        start = arrowTop,
        end = Offset(center.x + radius * 0.24f, center.y - radius * 0.16f),
        strokeWidth = 4f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawHitBurst(effect: HitBurstEffect, nowMs: Long) {
    val progress = ((nowMs - effect.createdAtMs) / 480f).coerceIn(0f, 1f)
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val color = when (effect.outcome) {
        HitOutcome.HEADSHOT -> GamingColors.HeadshotRed
        HitOutcome.BODY -> GamingColors.WarningAmber
        HitOutcome.MISS -> GamingColors.TextMuted
    }
    val expandRadius = 10f + progress * (if (effect.outcome == HitOutcome.HEADSHOT) 46f else 28f)
    drawCircle(
        color = color.copy(alpha = alpha * 0.85f),
        radius = expandRadius,
        center = Offset(effect.x, effect.y),
        style = Stroke(width = if (effect.outcome == HitOutcome.HEADSHOT) 4.5f else 2.5f)
    )
    if (effect.outcome == HitOutcome.HEADSHOT) {
        // علامة X متوهجة عند إصابة الرأس
        val r = 10f + progress * 14f
        val c = Offset(effect.x, effect.y)
        drawLine(color.copy(alpha = alpha), c + Offset(-r, -r), c + Offset(r, r), strokeWidth = 4f, cap = StrokeCap.Round)
        drawLine(color.copy(alpha = alpha), c + Offset(r, -r), c + Offset(-r, r), strokeWidth = 4f, cap = StrokeCap.Round)
    }
}
