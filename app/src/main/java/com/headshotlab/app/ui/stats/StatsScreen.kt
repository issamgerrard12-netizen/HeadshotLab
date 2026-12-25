package com.headshotlab.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.headshotlab.app.data.local.TrainingSessionEntity
import com.headshotlab.app.domain.TrainingMode
import com.headshotlab.app.ui.components.GamingCard
import com.headshotlab.app.ui.components.MetricChip
import com.headshotlab.app.ui.components.SectionHeader
import com.headshotlab.app.ui.components.SelectablePill
import com.headshotlab.app.ui.localization.AppStrings
import com.headshotlab.app.ui.localization.LocalAppStrings
import com.headshotlab.app.ui.theme.GamingColors
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader(
            title = strings.statsTitle,
            trailing = {
                if (state.sessions.isNotEmpty()) {
                    TextButton(onClick = { showClearDialog = true }) {
                        Text(strings.clearStatsBtn, color = GamingColors.HeadshotRed, fontSize = 12.sp)
                    }
                }
            }
        )

        // تصفية حسب وضع التدريب
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SelectablePill(
                text = strings.filterAll,
                selected = state.selectedModeFilter == null,
                onClick = { viewModel.setFilter(null) },
                modifier = Modifier.weight(0.8f),
                activeColor = GamingColors.AccentCyan
            )
            SelectablePill(
                text = strings.modeDragShot,
                selected = state.selectedModeFilter == TrainingMode.DRAG_SHOT,
                onClick = { viewModel.setFilter(TrainingMode.DRAG_SHOT) },
                modifier = Modifier.weight(1.1f),
                activeColor = GamingColors.HeadshotRed
            )
            SelectablePill(
                text = strings.modeReflex,
                selected = state.selectedModeFilter == TrainingMode.REFLEX_GRID,
                onClick = { viewModel.setFilter(TrainingMode.REFLEX_GRID) },
                modifier = Modifier.weight(1f),
                activeColor = GamingColors.HeadshotOrange
            )
            SelectablePill(
                text = strings.modeStrafe,
                selected = state.selectedModeFilter == TrainingMode.STRAFE_TRACKING,
                onClick = { viewModel.setFilter(TrainingMode.STRAFE_TRACKING) },
                modifier = Modifier.weight(1f),
                activeColor = GamingColors.PositiveGreen
            )
        }

        // مؤشرات الأداء الإجمالية
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricChip(
                label = strings.totalSessionsLabel,
                value = "${state.totalSessions}",
                accentColor = GamingColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            MetricChip(
                label = strings.overallHeadshotLabel,
                value = "${state.overallHeadshotPct.roundToInt()}%",
                accentColor = GamingColors.HeadshotRed,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricChip(
                label = strings.overallAccuracyLabel,
                value = "${state.overallAccuracyPct.roundToInt()}%",
                accentColor = GamingColors.PositiveGreen,
                modifier = Modifier.weight(1f)
            )
            MetricChip(
                label = strings.overallAvgSpeedLabel,
                value = if (state.overallAvgSpeedMs > 0f) {
                    "${state.overallAvgSpeedMs.roundToInt()} ${strings.msShort}"
                } else "--",
                accentColor = GamingColors.AccentCyan,
                modifier = Modifier.weight(1f)
            )
        }

        if (state.sessions.isEmpty()) {
            GamingCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.noStatsYet,
                        color = GamingColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            // 1. رسم بياني لتطور نسبة الهيد شوت اليومية
            ProgressLineChartCard(
                title = strings.chartHeadshotTitle,
                labels = state.dailyPoints.map { it.dayLabel },
                values = state.dailyPoints.map { it.avgHeadshotRate },
                maxValue = 100f,
                unitSuffix = "%",
                lineColor = GamingColors.HeadshotRed
            )

            // 2. رسم بياني لتطور الدقة اليومية
            ProgressLineChartCard(
                title = strings.chartAccuracyTitle,
                labels = state.dailyPoints.map { it.dayLabel },
                values = state.dailyPoints.map { it.avgAccuracyRate },
                maxValue = 100f,
                unitSuffix = "%",
                lineColor = GamingColors.PositiveGreen
            )

            // 3. رسم بياني لمتوسط سرعة رد الفعل / السحب
            val speedMax = (state.dailyPoints.maxOfOrNull { it.avgSpeedMs } ?: 500f).coerceAtLeast(300f) * 1.15f
            ProgressLineChartCard(
                title = strings.chartSpeedTitle,
                labels = state.dailyPoints.map { it.dayLabel },
                values = state.dailyPoints.map { it.avgSpeedMs },
                maxValue = speedMax,
                unitSuffix = " ${strings.msShort}",
                lineColor = GamingColors.AccentCyan
            )

            // قائمة أحدث الجلسات
            GamingCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(title = strings.recentSessionsTitle)
                    state.sessions.take(15).forEach { session ->
                        SessionHistoryRow(session = session, strings = strings)
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = GamingColors.Surface,
            title = {
                Text(strings.clearStatsConfirmTitle, color = GamingColors.TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(strings.clearStatsConfirmMsg, color = GamingColors.TextSecondary, fontSize = 13.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllHistory()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GamingColors.HeadshotRed)
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.cancel, color = GamingColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProgressLineChartCard(
    title: String,
    labels: List<String>,
    values: List<Float>,
    maxValue: Float,
    unitSuffix: String,
    lineColor: Color
) {
    GamingCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = GamingColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                val latest = values.lastOrNull()?.roundToInt() ?: 0
                Text("$latest$unitSuffix", color = lineColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(GamingColors.Background)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // خطوط مرجعية أفقية
                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val y = size.height * frac
                    drawLine(
                        color = GamingColors.SurfaceHighlight,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.2f
                    )
                }

                if (values.isEmpty()) return@Canvas

                val stepX = if (values.size > 1) size.width / (values.size - 1) else 0f
                val points = values.mapIndexed { idx, value ->
                    val x = if (values.size == 1) size.width / 2f else idx * stepX
                    val normY = (value / maxValue.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val y = size.height - normY * size.height
                    Offset(x, y)
                }

                if (points.size >= 2) {
                    val areaPath = Path().apply {
                        moveTo(points.first().x, size.height)
                        points.forEach { lineTo(it.x, it.y) }
                        lineTo(points.last().x, size.height)
                        close()
                    }
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent)
                        )
                    )

                    val strokePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(
                        path = strokePath,
                        color = lineColor,
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                    )
                }

                points.forEach { pt ->
                    drawCircle(color = GamingColors.Background, radius = 7f, center = pt)
                    drawCircle(color = lineColor, radius = 4.8f, center = pt)
                }
            }

            if (labels.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(labels.first(), color = GamingColors.TextMuted, fontSize = 10.sp)
                    if (labels.size > 2) {
                        Text(labels[labels.size / 2], color = GamingColors.TextMuted, fontSize = 10.sp)
                    }
                    if (labels.size > 1) {
                        Text(labels.last(), color = GamingColors.TextMuted, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionHistoryRow(
    session: TrainingSessionEntity,
    strings: AppStrings
) {
    val modeLabel = when (TrainingMode.fromKey(session.mode)) {
        TrainingMode.DRAG_SHOT -> strings.modeDragShot
        TrainingMode.REFLEX_GRID -> strings.modeReflex
        TrainingMode.STRAFE_TRACKING -> strings.modeStrafe
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(GamingColors.SurfaceElevated)
            .border(1.dp, GamingColors.Border, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$modeLabel • ${session.dayKey}",
                color = GamingColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
            Text(
                text = "HS ${session.headshots} / Body ${session.bodyShots} / Miss ${session.misses}",
                color = GamingColors.TextSecondary,
                fontSize = 11.sp
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "${session.headshotRate.roundToInt()}%",
                color = GamingColors.HeadshotRed,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = "${session.accuracyRate.roundToInt()}%",
                color = GamingColors.PositiveGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = "${session.avgReactionMs.roundToInt()}${strings.msShort}",
                color = GamingColors.AccentCyan,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
        }
    }
}
