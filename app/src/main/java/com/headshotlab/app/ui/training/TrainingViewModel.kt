package com.headshotlab.app.ui.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.headshotlab.app.data.local.FireButtonConfig
import com.headshotlab.app.data.local.HeadshotLabRepository
import com.headshotlab.app.data.local.TrainingSessionEntity
import com.headshotlab.app.domain.Difficulty
import com.headshotlab.app.domain.DragShotFeedback
import com.headshotlab.app.domain.HitOutcome
import com.headshotlab.app.domain.SessionDuration
import com.headshotlab.app.domain.TrainingMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TrainingUiState(
    val mode: TrainingMode = TrainingMode.DRAG_SHOT,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val duration: SessionDuration = SessionDuration.SEC_30,
    val isRunning: Boolean = false,
    val isEditingFireButton: Boolean = false,
    val remainingSec: Int = 30,
    val elapsedSec: Int = 0,
    val totalShots: Int = 0,
    val headshots: Int = 0,
    val bodyShots: Int = 0,
    val misses: Int = 0,
    val avgSpeedMs: Float = 0f,
    val avgDragAngleDeg: Float = 90f,
    val trackingPercent: Float = 0f,
    val lastFeedback: DragShotFeedback? = null,
    val completedSession: TrainingSessionEntity? = null
) {
    val headshotRate: Float
        get() = if (totalShots == 0) 0f else (headshots * 100f / totalShots)

    val accuracyRate: Float
        get() = if (totalShots == 0) 0f else ((headshots + bodyShots) * 100f / totalShots)
}

class TrainingViewModel(
    private val repository: HeadshotLabRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrainingUiState())
    val uiState: StateFlow<TrainingUiState> = _uiState.asStateFlow()

    val fireButtonConfig: StateFlow<FireButtonConfig> = repository.preferences.fireButtonConfig
    val hapticsEnabled: StateFlow<Boolean> = repository.preferences.hapticsEnabled

    private var timerJob: Job? = null
    private val recordedSpeeds = mutableListOf<Float>()
    private val recordedAngles = mutableListOf<Float>()
    private var trackingFramesOnTarget = 0L
    private var trackingFramesTotal = 0L

    fun selectMode(mode: TrainingMode) {
        stopTimerOnly()
        _uiState.update {
            it.copy(
                mode = mode,
                isRunning = false,
                isEditingFireButton = false,
                remainingSec = it.duration.seconds,
                elapsedSec = 0,
                lastFeedback = null,
                completedSession = null
            )
        }
    }

    fun selectDifficulty(difficulty: Difficulty) {
        if (_uiState.value.isRunning) return
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    fun selectDuration(duration: SessionDuration) {
        if (_uiState.value.isRunning) return
        _uiState.update {
            it.copy(
                duration = duration,
                remainingSec = duration.seconds
            )
        }
    }

    fun toggleEditFireButton() {
        if (_uiState.value.isRunning) return
        _uiState.update { it.copy(isEditingFireButton = !it.isEditingFireButton) }
    }

    fun updateFireButton(config: FireButtonConfig) {
        repository.preferences.updateFireButtonConfig(config)
    }

    fun resetFireButton() {
        repository.preferences.resetFireButtonConfig()
    }

    fun startSession() {
        stopTimerOnly()
        recordedSpeeds.clear()
        recordedAngles.clear()
        trackingFramesOnTarget = 0L
        trackingFramesTotal = 0L

        val durSec = _uiState.value.duration.seconds
        _uiState.update {
            it.copy(
                isRunning = true,
                isEditingFireButton = false,
                remainingSec = durSec,
                elapsedSec = 0,
                totalShots = 0,
                headshots = 0,
                bodyShots = 0,
                misses = 0,
                avgSpeedMs = 0f,
                avgDragAngleDeg = 90f,
                trackingPercent = 0f,
                lastFeedback = null,
                completedSession = null
            )
        }

        timerJob = viewModelScope.launch {
            while (_uiState.value.isRunning) {
                delay(1000L)
                val current = _uiState.value
                if (!current.isRunning) break
                val nextElapsed = current.elapsedSec + 1
                if (current.duration == SessionDuration.FREE) {
                    _uiState.update { it.copy(elapsedSec = nextElapsed) }
                } else {
                    val nextRem = (current.remainingSec - 1).coerceAtLeast(0)
                    _uiState.update {
                        it.copy(
                            remainingSec = nextRem,
                            elapsedSec = nextElapsed
                        )
                    }
                    if (nextRem == 0) {
                        finishAndSaveSession()
                        break
                    }
                }
            }
        }
    }

    fun recordShot(feedback: DragShotFeedback) {
        if (!_uiState.value.isRunning) return

        recordedSpeeds.add(feedback.dragDurationMs.toFloat())
        if (feedback.dragDistancePx > 1f) {
            recordedAngles.add(feedback.dragAngleDeg)
        }

        val avgSpeed = recordedSpeeds.average().toFloat()
        val avgAngle = if (recordedAngles.isEmpty()) 90f else recordedAngles.average().toFloat()

        _uiState.update { s ->
            s.copy(
                totalShots = s.totalShots + 1,
                headshots = s.headshots + if (feedback.outcome == HitOutcome.HEADSHOT) 1 else 0,
                bodyShots = s.bodyShots + if (feedback.outcome == HitOutcome.BODY) 1 else 0,
                misses = s.misses + if (feedback.outcome == HitOutcome.MISS) 1 else 0,
                avgSpeedMs = avgSpeed,
                avgDragAngleDeg = avgAngle,
                lastFeedback = feedback
            )
        }
    }

    fun recordTrackingSample(onTarget: Boolean) {
        if (!_uiState.value.isRunning) return
        trackingFramesTotal++
        if (onTarget) trackingFramesOnTarget++
        if (trackingFramesTotal % 6L == 0L) {
            val pct = (trackingFramesOnTarget * 100f / trackingFramesTotal.coerceAtLeast(1L))
            _uiState.update { it.copy(trackingPercent = pct) }
        }
    }

    fun finishAndSaveSession() {
        stopTimerOnly()
        val s = _uiState.value
        _uiState.update { it.copy(isRunning = false) }

        if (s.totalShots == 0 && trackingFramesTotal == 0L) {
            return
        }

        val now = System.currentTimeMillis()
        val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        val effectiveAccuracy = if (s.mode == TrainingMode.STRAFE_TRACKING && s.totalShots == 0) {
            s.trackingPercent
        } else {
            s.accuracyRate
        }

        val entity = TrainingSessionEntity(
            timestampMillis = now,
            dayKey = dayKey,
            mode = s.mode.dbKey,
            difficulty = s.difficulty.dbKey,
            durationSec = if (s.duration == SessionDuration.FREE) s.elapsedSec else s.duration.seconds,
            totalShots = s.totalShots,
            headshots = s.headshots,
            bodyShots = s.bodyShots,
            misses = s.misses,
            headshotRate = s.headshotRate,
            accuracyRate = effectiveAccuracy,
            avgReactionMs = s.avgSpeedMs,
            avgDragAngleDeg = s.avgDragAngleDeg
        )

        viewModelScope.launch {
            repository.saveSession(entity)
            _uiState.update { it.copy(completedSession = entity) }
        }
    }

    fun dismissSummary() {
        _uiState.update { it.copy(completedSession = null) }
    }

    private fun stopTimerOnly() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopTimerOnly()
    }

    class Factory(private val repository: HeadshotLabRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TrainingViewModel(repository) as T
        }
    }
}
