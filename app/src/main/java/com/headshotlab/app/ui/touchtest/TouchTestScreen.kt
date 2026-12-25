package com.headshotlab.app.ui.touchtest

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headshotlab.app.domain.HapticsHelper
import com.headshotlab.app.domain.TouchDragReport
import com.headshotlab.app.domain.TouchMetricsCalculator
import com.headshotlab.app.domain.TouchSample
import com.headshotlab.app.ui.components.GamingCard
import com.headshotlab.app.ui.components.MetricChip
import com.headshotlab.app.ui.components.SectionHeader
import com.headshotlab.app.ui.localization.LocalAppStrings
import com.headshotlab.app.ui.theme.GamingColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class TapPhase {
    IDLE,
    WAITING,
    READY,
    TOO_EARLY
}

@Composable
fun TouchTestScreen(
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    // حالة اختبار استجابة النقر
    var tapPhase by remember { mutableStateOf(TapPhase.IDLE) }
    var greenAtNanos by remember { mutableLongStateOf(0L) }
    val tapResults = remember { mutableStateListOf<Long>() }
    var lastTapMs by remember { mutableStateOf<Long?>(null) }

    // حالة مختبر سلاسة السحب العمودي
    val livePath = remember { mutableStateListOf<TouchSample>() }
    var lastDragReport by remember { mutableStateOf<TouchDragReport?>(null) }

    LaunchedEffect(tapPhase) {
        if (tapPhase == TapPhase.WAITING) {
            delay(Random.nextLong(1350L, 3400L))
            if (tapPhase == TapPhase.WAITING) {
                greenAtNanos = SystemClock.elapsedRealtimeNanos()
                tapPhase = TapPhase.READY
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ======================= 1. اختبار زمن استجابة النقر =======================
        GamingCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = strings.tapResponseTitle,
                    subtitle = strings.tapResponseDesc,
                    trailing = {
                        if (tapResults.isNotEmpty()) {
                            TextButton(onClick = {
                                tapResults.clear()
                                lastTapMs = null
                                tapPhase = TapPhase.IDLE
                            }) {
                                Text(strings.resetTest, color = GamingColors.AccentCyan, fontSize = 12.sp)
                            }
                        }
                    }
                )

                val (padColor, padBorder, padPrompt) = when (tapPhase) {
                    TapPhase.IDLE -> Triple(
                        GamingColors.SurfaceElevated,
                        GamingColors.AccentCyan,
                        strings.tapStartPrompt
                    )
                    TapPhase.WAITING -> Triple(
                        GamingColors.HeadshotRed.copy(alpha = 0.25f),
                        GamingColors.HeadshotRed,
                        strings.tapWaitPrompt
                    )
                    TapPhase.READY -> Triple(
                        GamingColors.PositiveGreen.copy(alpha = 0.35f),
                        GamingColors.PositiveGreen,
                        strings.tapNowPrompt
                    )
                    TapPhase.TOO_EARLY -> Triple(
                        GamingColors.WarningAmber.copy(alpha = 0.25f),
                        GamingColors.WarningAmber,
                        strings.tapTooEarly
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(padColor)
                        .border(2.dp, padBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            when (tapPhase) {
                                TapPhase.IDLE, TapPhase.TOO_EARLY -> tapPhase = TapPhase.WAITING
                                TapPhase.WAITING -> tapPhase = TapPhase.TOO_EARLY
                                TapPhase.READY -> {
                                    val elapsedMs = ((SystemClock.elapsedRealtimeNanos() - greenAtNanos) / 1_000_000L)
                                        .coerceAtLeast(1L)
                                    lastTapMs = elapsedMs
                                    tapResults.add(elapsedMs)
                                    HapticsHelper.triggerLightTick(context, hapticsEnabled)
                                    tapPhase = TapPhase.IDLE
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = padPrompt,
                            color = GamingColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        if (lastTapMs != null && tapPhase == TapPhase.IDLE) {
                            Text(
                                text = "${lastTapMs} ${strings.msShort}",
                                color = GamingColors.PositiveGreen,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricChip(
                        label = strings.tapLastMs,
                        value = lastTapMs?.let { "$it ${strings.msShort}" } ?: "--",
                        accentColor = GamingColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        label = strings.tapBestMs,
                        value = tapResults.minOrNull()?.let { "$it ${strings.msShort}" } ?: "--",
                        accentColor = GamingColors.PositiveGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        label = strings.tapAvgMs,
                        value = if (tapResults.isNotEmpty()) "${tapResults.average().roundToInt()} ${strings.msShort}" else "--",
                        accentColor = GamingColors.AccentCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // ======================= 2. اختبار سلاسة السحب العمودي =======================
        GamingCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = strings.dragSmoothnessTitle,
                    subtitle = strings.dragSmoothnessDesc
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GamingColors.Background)
                        .border(1.5.dp, GamingColors.Border, RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val samples = mutableListOf<TouchSample>()
                                val startSample = TouchSample(
                                    x = down.position.x,
                                    y = down.position.y,
                                    timestampNanos = SystemClock.elapsedRealtimeNanos()
                                )
                                samples.add(startSample)
                                livePath.clear()
                                livePath.add(startSample)

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    val sample = TouchSample(
                                        x = change.position.x,
                                        y = change.position.y,
                                        timestampNanos = SystemClock.elapsedRealtimeNanos()
                                    )
                                    samples.add(sample)
                                    livePath.add(sample)
                                    change.consume()
                                    if (!change.pressed) break
                                }

                                val report = TouchMetricsCalculator.analyzeVerticalDrag(samples)
                                if (report != null) {
                                    lastDragReport = report
                                    if (report.smoothnessScore >= 80) {
                                        HapticsHelper.triggerHeadshotPulse(context, hapticsEnabled)
                                    } else {
                                        HapticsHelper.triggerLightTick(context, hapticsEnabled)
                                    }
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // خط الدليل العمودي المثالي في المنتصف
                        drawLine(
                            color = GamingColors.Border,
                            start = Offset(size.width / 2f, 24f),
                            end = Offset(size.width / 2f, size.height - 24f),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                        // منطقة البداية بالأسفل والهدف بالأعلى
                        drawCircle(
                            color = GamingColors.HeadshotRed.copy(alpha = 0.28f),
                            radius = 20f,
                            center = Offset(size.width / 2f, 34f)
                        )
                        drawCircle(
                            color = GamingColors.AccentCyan.copy(alpha = 0.24f),
                            radius = 22f,
                            center = Offset(size.width / 2f, size.height - 34f)
                        )

                        // رسم مسار السحب الحقيقي للمستخدم
                        for (i in 1 until livePath.size) {
                            val p1 = livePath[i - 1]
                            val p2 = livePath[i]
                            val ratio = i.toFloat() / livePath.size.coerceAtLeast(1)
                            val segmentColor = Color(
                                red = (0.22f + 0.78f * ratio).coerceIn(0f, 1f),
                                green = (0.74f - 0.40f * ratio).coerceIn(0f, 1f),
                                blue = (0.97f - 0.72f * ratio).coerceIn(0f, 1f)
                            )
                            drawLine(
                                color = segmentColor,
                                start = Offset(p1.x, p1.y),
                                end = Offset(p2.x, p2.y),
                                strokeWidth = 6f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    if (livePath.isEmpty()) {
                        Text(
                            text = strings.swipeUpHere,
                            color = GamingColors.TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                val report = lastDragReport
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricChip(
                        label = strings.smoothnessLabel,
                        value = report?.let { "${it.smoothnessScore}%" } ?: "--",
                        accentColor = if ((report?.smoothnessScore ?: 0) >= 75) GamingColors.PositiveGreen else GamingColors.WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        label = strings.straightnessLabel,
                        value = report?.let { "${it.straightnessScore}%" } ?: "--",
                        accentColor = GamingColors.AccentCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        label = strings.samplingRateLabel,
                        value = report?.let { "${it.estimatedSamplingHz} ${strings.hzShort}" } ?: "--",
                        accentColor = GamingColors.HeadshotOrange,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricChip(
                        label = strings.jitterLabel,
                        value = report?.let { String.format("%.1f %s", it.jitterMs, strings.msShort) } ?: "--",
                        accentColor = GamingColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        label = strings.dragDurationLabel,
                        value = report?.let { "${it.durationMs.roundToInt()} ${strings.msShort}" } ?: "--",
                        accentColor = GamingColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
