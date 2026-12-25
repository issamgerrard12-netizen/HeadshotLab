package com.headshotlab.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.headshotlab.app.data.local.HeadshotLabRepository
import com.headshotlab.app.data.local.TrainingSessionEntity
import com.headshotlab.app.domain.TrainingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DailyProgressPoint(
    val dayLabel: String, // MM-dd
    val avgHeadshotRate: Float,
    val avgAccuracyRate: Float,
    val avgSpeedMs: Float
)

data class StatsUiState(
    val selectedModeFilter: TrainingMode? = null, // null = All
    val sessions: List<TrainingSessionEntity> = emptyList(),
    val dailyPoints: List<DailyProgressPoint> = emptyList(),
    val totalSessions: Int = 0,
    val overallHeadshotPct: Float = 0f,
    val overallAccuracyPct: Float = 0f,
    val overallAvgSpeedMs: Float = 0f
)

class StatsViewModel(
    private val repository: HeadshotLabRepository
) : ViewModel() {

    private val selectedFilter = MutableStateFlow<TrainingMode?>(null)

    val uiState: StateFlow<StatsUiState> = combine(
        repository.observeAllSessions(),
        selectedFilter
    ) { allSessions, filter ->
        val filtered = if (filter == null) {
            allSessions
        } else {
            allSessions.filter { it.mode == filter.dbKey }
        }

        // تجميع النتائج اليومية للرسم البياني (آخر 10 أيام تدريبية بترتيب زمني تصاعدي)
        val daily = filtered
            .groupBy { it.dayKey }
            .toSortedMap()
            .entries
            .toList()
            .takeLast(10)
            .map { (dayKey, daySessions) ->
                val shortLabel = if (dayKey.length >= 10) dayKey.substring(5, 10) else dayKey
                val validSpeeds = daySessions.map { it.avgReactionMs }.filter { it > 0f }
                DailyProgressPoint(
                    dayLabel = shortLabel,
                    avgHeadshotRate = daySessions.map { it.headshotRate }.average().toFloat(),
                    avgAccuracyRate = daySessions.map { it.accuracyRate }.average().toFloat(),
                    avgSpeedMs = if (validSpeeds.isEmpty()) 0f else validSpeeds.average().toFloat()
                )
            }

        val validOverallSpeeds = filtered.map { it.avgReactionMs }.filter { it > 0f }

        StatsUiState(
            selectedModeFilter = filter,
            sessions = filtered,
            dailyPoints = daily,
            totalSessions = filtered.size,
            overallHeadshotPct = if (filtered.isEmpty()) 0f else filtered.map { it.headshotRate }.average().toFloat(),
            overallAccuracyPct = if (filtered.isEmpty()) 0f else filtered.map { it.accuracyRate }.average().toFloat(),
            overallAvgSpeedMs = if (validOverallSpeeds.isEmpty()) 0f else validOverallSpeeds.average().toFloat()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = StatsUiState()
    )

    fun setFilter(mode: TrainingMode?) {
        selectedFilter.value = mode
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllSessions()
        }
    }

    class Factory(private val repository: HeadshotLabRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatsViewModel(repository) as T
        }
    }
}
