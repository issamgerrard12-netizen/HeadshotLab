package com.headshotlab.app.ui.training

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.headshotlab.app.domain.Difficulty
import com.headshotlab.app.domain.DragTip
import com.headshotlab.app.domain.HitOutcome
import com.headshotlab.app.domain.SessionDuration
import com.headshotlab.app.domain.TrainingMode
import com.headshotlab.app.ui.components.GamingCard
import com.headshotlab.app.ui.components.MetricChip
import com.headshotlab.app.ui.components.SelectablePill
import com.headshotlab.app.ui.localization.AppStrings
import com.headshotlab.app.ui.localization.LocalAppStrings
import com.headshotlab.app.ui.theme.GamingColors
import kotlin.math.roundToInt

@Composable
fun TrainingScreen(
    viewModel: TrainingViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val fireConfig by viewModel.fireButtonConfig.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. اختيار وضع التدريب (3 أوضاع)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SelectablePill(
                text = strings.modeDragShot,
                selected = state.mode == TrainingMode.DRAG_SHOT,
                onClick = { viewModel.selectMode(TrainingMode.DRAG_SHOT) },
                modifier = Modifier.weight(1f),
                activeColor = GamingColors.HeadshotRed
            )
            SelectablePill(
                text = strings.modeReflex,
                selected = state.mode == TrainingMode.REFLEX_GRID,
                onClick = { viewModel.selectMode(TrainingMode.REFLEX_GRID) },
                modifier = Modifier.weight(1f),
                activeColor = GamingColors.HeadshotOrange
            )
            SelectablePill(
                text = strings.modeStrafe,
                selected = state.mode == TrainingMode.STRAFE_TRACKING,
                onClick = { viewModel.selectMode(TrainingMode.STRAFE_TRACKING) },
                modifier = Modifier.weight(1f),
                activeColor = GamingColors.AccentCyan
            )
        }

        // 2. الصعوبة + المؤقت (تُغلق أثناء الجلسة لتجنب التشتيت)
        if (!state.isRunning) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SelectablePill(
                    text = strings.diffEasy,
                    selected = state.difficulty == Difficulty.EASY,
                    onClick = { viewModel.selectDifficulty(Difficulty.EASY) },
                    modifier = Modifier.weight(1f),
                    activeColor = GamingColors.PositiveGreen
                )
                SelectablePill(
                    text = strings.diffMedium,
                    selected = state.difficulty == Difficulty.MEDIUM,
                    onClick = { viewModel.selectDifficulty(Difficulty.MEDIUM) },
                    modifier = Modifier.weight(1f),
                    activeColor = GamingColors.WarningAmber
                )
                SelectablePill(
                    text = strings.diffPro,
                    selected = state.difficulty == Difficulty.PRO,
                    onClick = { viewModel.selectDifficulty(Difficulty.PRO) },
                    modifier = Modifier.weight(1f),
                    activeColor = GamingColors.HeadshotRed
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectablePill(
                    text = strings.timer30s,
                    selected = state.duration == SessionDuration.SEC_30,
                    onClick = { viewModel.selectDuration(SessionDuration.SEC_30) },
                    modifier = Modifier.weight(1f),
                    activeColor = GamingColors.AccentCyan
                )
                SelectablePill(
                    text = strings.timer60s,
                    selected = state.duration == SessionDuration.SEC_60,
                    onClick = { viewModel.selectDuration(SessionDuration.SEC_60) },
                    modifier = Modifier.weight(1f),
                    activeColor = GamingColors.AccentCyan
                )
                SelectablePill(
                    text = strings.timerFree,
                    selected = state.duration == SessionDuration.FREE,
                    onClick = { viewModel.selectDuration(SessionDuration.FREE) },
                    modifier = Modifier.weight(1f),
                    activeColor = GamingColors.AccentCyan
                )
                if (state.mode == TrainingMode.DRAG_SHOT || state.mode == TrainingMode.STRAFE_TRACKING) {
                    SelectablePill(
                        text = if (state.isEditingFireButton) strings.doneEditing else strings.editFireButton,
                        selected = state.isEditingFireButton,
                        onClick = { viewModel.toggleEditFireButton() },
                        modifier = Modifier.weight(1.25f),
                        activeColor = GamingColors.HeadshotOrange
                    )
                }
            }
        }

        // 3. شريط المؤشرات الحية (HUD)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val timerText = if (state.duration == SessionDuration.FREE) {
                "${state.elapsedSec}${strings.secondsShort}"
            } else {
                "${state.remainingSec}${strings.secondsShort}"
            }
            MetricChip(
                label = if (state.duration == SessionDuration.FREE) strings.timerFree else "⏱",
                value = timerText,
                accentColor = GamingColors.AccentCyan,
                modifier = Modifier.weight(0.85f)
            )
            MetricChip(
                label = strings.metricHeadshotPct,
                value = "${state.headshotRate.roundToInt()}%",
                accentColor = GamingColors.HeadshotRed,
                modifier = Modifier.weight(1f)
            )
            MetricChip(
                label = if (state.mode == TrainingMode.STRAFE_TRACKING) strings.metricTrackingPct else strings.metricAccuracyPct,
                value = if (state.mode == TrainingMode.STRAFE_TRACKING) {
                    "${state.trackingPercent.roundToInt()}%"
                } else {
                    "${state.accuracyRate.roundToInt()}%"
                },
                accentColor = GamingColors.PositiveGreen,
                modifier = Modifier.weight(1f)
            )
            MetricChip(
                label = strings.metricAvgMs,
                value = if (state.avgSpeedMs > 0f) "${state.avgSpeedMs.roundToInt()}${strings.msShort}" else "--",
                accentColor = GamingColors.WarningAmber,
                modifier = Modifier.weight(1f)
            )
        }

        // 4. شريط التقييم الفوري بعد كل محاولة (النتيجة + السرعة + الزاوية + النصيحة)
        FeedbackBanner(
            state = state,
            strings = strings
        )

        // 5. لوحة تخصيص حجم زر الإطلاق عند تفعيل وضع التعديل
        if (state.isEditingFireButton && !state.isRunning) {
            GamingCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = GamingColors.AccentCyan
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.fireButtonSizeLabel}: ${fireConfig.sizeDp.roundToInt()} dp",
                            color = GamingColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = { viewModel.resetFireButton() }) {
                            Text(strings.resetButton, color = GamingColors.AccentCyan, fontSize = 12.sp)
                        }
                    }
                    Slider(
                        value = fireConfig.sizeDp,
                        onValueChange = { viewModel.updateFireButton(fireConfig.copy(sizeDp = it)) },
                        valueRange = 48f..104f,
                        colors = SliderDefaults.colors(
                            thumbColor = GamingColors.HeadshotOrange,
                            activeTrackColor = GamingColors.HeadshotOrange
                        )
                    )
                    Text(
                        text = strings.editButtonHint,
                        color = GamingColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // 6. ساحة التدريب التفاعلية (Canvas 60FPS+)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (state.mode) {
                TrainingMode.DRAG_SHOT -> DragShotArenaCanvas(
                    difficulty = state.difficulty,
                    isRunning = state.isRunning,
                    isEditingButton = state.isEditingFireButton,
                    fireButtonConfig = fireConfig,
                    hapticsEnabled = hapticsEnabled,
                    onUpdateFireButton = { viewModel.updateFireButton(it) },
                    onShotEvaluated = { viewModel.recordShot(it) },
                    modifier = Modifier.fillMaxSize()
                )
                TrainingMode.REFLEX_GRID -> ReflexGridArenaCanvas(
                    difficulty = state.difficulty,
                    isRunning = state.isRunning,
                    hapticsEnabled = hapticsEnabled,
                    onShotEvaluated = { viewModel.recordShot(it) },
                    modifier = Modifier.fillMaxSize()
                )
                TrainingMode.STRAFE_TRACKING -> StrafeTrackingArenaCanvas(
                    difficulty = state.difficulty,
                    isRunning = state.isRunning,
                    fireButtonConfig = fireConfig,
                    hapticsEnabled = hapticsEnabled,
                    onTrackingSample = { viewModel.recordTrackingSample(it) },
                    onShotEvaluated = { viewModel.recordShot(it) },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // غطاء تعليمات خفيف قبل بدء الجلسة (إذا لم يكن المستخدم في وضع تعديل الزر)
            if (!state.isRunning && !state.isEditingFireButton) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GamingColors.Surface.copy(alpha = 0.90f))
                        .border(1.dp, GamingColors.Border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    val hint = when (state.mode) {
                        TrainingMode.DRAG_SHOT -> strings.dragShotInstruction
                        TrainingMode.REFLEX_GRID -> strings.reflexInstruction
                        TrainingMode.STRAFE_TRACKING -> strings.strafeInstruction
                    }
                    Text(
                        text = hint,
                        color = GamingColors.TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 7. زر البدء أو الإنهاء والحفظ
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!state.isRunning) {
                Button(
                    onClick = { viewModel.startSession() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GamingColors.HeadshotOrange)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.startSession, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            } else {
                OutlinedButton(
                    onClick = { viewModel.finishAndSaveSession() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GamingColors.HeadshotRed)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.stopAndSave, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }

    // نافذة ملخص الجلسة بعد الانتهاء والحفظ في Room
    state.completedSession?.let { summary ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissSummary() },
            containerColor = GamingColors.Surface,
            title = {
                Text(
                    text = strings.sessionCompleteTitle,
                    color = GamingColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricChip(
                            label = strings.metricHeadshotPct,
                            value = "${summary.headshotRate.roundToInt()}%",
                            accentColor = GamingColors.HeadshotRed,
                            modifier = Modifier.weight(1f)
                        )
                        MetricChip(
                            label = strings.metricAccuracyPct,
                            value = "${summary.accuracyRate.roundToInt()}%",
                            accentColor = GamingColors.PositiveGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricChip(
                            label = strings.metricShots,
                            value = "${summary.totalShots}",
                            accentColor = GamingColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricChip(
                            label = strings.metricAvgMs,
                            value = "${summary.avgReactionMs.roundToInt()} ${strings.msShort}",
                            accentColor = GamingColors.WarningAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = strings.sessionSavedNote,
                        color = GamingColors.PositiveGreen,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissSummary()
                        viewModel.startSession()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GamingColors.HeadshotOrange)
                ) {
                    Text(strings.playAgain)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissSummary() }) {
                    Text(strings.close, color = GamingColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun FeedbackBanner(
    state: TrainingUiState,
    strings: AppStrings
) {
    val fb = state.lastFeedback
    val (badgeText, badgeColor) = when (fb?.outcome) {
        HitOutcome.HEADSHOT -> strings.resultHeadshot to GamingColors.HeadshotRed
        HitOutcome.BODY -> strings.resultBody to GamingColors.WarningAmber
        HitOutcome.MISS -> strings.resultMiss to GamingColors.TextMuted
        null -> when (state.mode) {
            TrainingMode.DRAG_SHOT -> strings.modeDragShot to GamingColors.HeadshotOrange
            TrainingMode.REFLEX_GRID -> strings.modeReflex to GamingColors.AccentCyan
            TrainingMode.STRAFE_TRACKING -> strings.modeStrafe to GamingColors.AccentCyan
        }
    }

    val tipText = when (fb?.tip) {
        DragTip.PERFECT_HEADSHOT -> strings.tipPerfectHeadshot
        DragTip.DRAG_HIGHER -> strings.tipDragHigher
        DragTip.OVERSHOT_HIGH -> strings.tipOvershotHigh
        DragTip.STRAIGHTEN_ANGLE -> strings.tipStraightenAngle
        DragTip.DRAG_FASTER -> strings.tipDragFaster
        null -> if (state.mode == TrainingMode.STRAFE_TRACKING) strings.trackHint else strings.offlineSafeBadge
    }

    GamingCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = badgeColor.copy(alpha = 0.55f),
        containerColor = GamingColors.Surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = badgeText,
                    color = badgeColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Text(
                    text = tipText,
                    color = GamingColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
            if (fb != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${fb.dragDurationMs}${strings.msShort}",
                            color = GamingColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(strings.metricSpeedMs, color = GamingColors.TextMuted, fontSize = 10.sp)
                    }
                    if (state.mode != TrainingMode.REFLEX_GRID) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${fb.dragAngleDeg.roundToInt()}°",
                                color = GamingColors.AccentCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(strings.metricAngleDeg, color = GamingColors.TextMuted, fontSize = 10.sp)
                        }
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = GamingColors.TextMuted
                )
            }
        }
    }
}
