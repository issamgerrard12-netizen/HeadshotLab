package com.headshotlab.app.ui.sensitivity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.headshotlab.app.data.local.HeadshotLabRepository
import com.headshotlab.app.data.local.SensitivityProfileEntity
import com.headshotlab.app.domain.Playstyle
import com.headshotlab.app.domain.SensitivityCalculator
import com.headshotlab.app.domain.SensitivityInput
import com.headshotlab.app.domain.SensitivityRecommendation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SensitivityUiState(
    val input: SensitivityInput = SensitivityInput(),
    val recommendation: SensitivityRecommendation = SensitivityCalculator.calculate(SensitivityInput()),
    val compareMode: Boolean = false,
    val selectedCompareIds: List<Long> = emptyList()
)

class SensitivityViewModel(
    private val repository: HeadshotLabRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SensitivityUiState())
    val uiState: StateFlow<SensitivityUiState> = _uiState.asStateFlow()

    val savedProfiles: StateFlow<List<SensitivityProfileEntity>> =
        repository.observeAllProfiles().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    fun updateInput(transform: (SensitivityInput) -> SensitivityInput) {
        _uiState.update { state ->
            val updated = transform(state.input)
            state.copy(
                input = updated,
                recommendation = SensitivityCalculator.calculate(updated)
            )
        }
    }

    fun saveCurrentProfile(name: String, notes: String) {
        val state = _uiState.value
        val rec = state.recommendation
        val inp = state.input
        val entity = SensitivityProfileEntity(
            name = name.trim().ifEmpty { "Profile ${System.currentTimeMillis() % 1000}" },
            createdAtMillis = System.currentTimeMillis(),
            screenInches = inp.screenInches,
            dpi = inp.dpi,
            refreshRateHz = inp.refreshRateHz,
            ramGb = inp.ramGb,
            playstyle = inp.playstyle.dbKey,
            fingerCount = inp.fingerCount,
            general = rec.general,
            redDot = rec.redDot,
            scope2x = rec.scope2x,
            scope4x = rec.scope4x,
            sniperScope = rec.sniperScope,
            freeLook = rec.freeLook,
            fireButtonSize = rec.fireButtonSize,
            notes = notes.trim()
        )
        viewModelScope.launch {
            repository.saveProfile(entity)
        }
    }

    fun loadProfile(profile: SensitivityProfileEntity) {
        val loadedInput = SensitivityInput(
            screenInches = profile.screenInches,
            dpi = profile.dpi,
            refreshRateHz = profile.refreshRateHz,
            ramGb = profile.ramGb,
            playstyle = Playstyle.fromKey(profile.playstyle),
            fingerCount = profile.fingerCount
        )
        _uiState.update {
            it.copy(
                input = loadedInput,
                recommendation = SensitivityRecommendation(
                    general = profile.general,
                    redDot = profile.redDot,
                    scope2x = profile.scope2x,
                    scope4x = profile.scope4x,
                    sniperScope = profile.sniperScope,
                    freeLook = profile.freeLook,
                    fireButtonSize = profile.fireButtonSize
                )
            )
        }
    }

    fun deleteProfile(profile: SensitivityProfileEntity) {
        viewModelScope.launch {
            repository.deleteProfile(profile)
            _uiState.update { state ->
                state.copy(selectedCompareIds = state.selectedCompareIds.filterNot { it == profile.id })
            }
        }
    }

    fun toggleCompareMode() {
        _uiState.update { state ->
            state.copy(
                compareMode = !state.compareMode,
                selectedCompareIds = emptyList()
            )
        }
    }

    fun toggleCompareSelection(profileId: Long) {
        _uiState.update { state ->
            val current = state.selectedCompareIds
            val next = when {
                profileId in current -> current - profileId
                current.size < 2 -> current + profileId
                else -> listOf(current.last(), profileId)
            }
            state.copy(selectedCompareIds = next)
        }
    }

    class Factory(private val repository: HeadshotLabRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SensitivityViewModel(repository) as T
        }
    }
}
