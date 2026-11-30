package io.github.aedev.flow.ui.screens.settings.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.data.local.PlayerPreferences
import io.github.aedev.flow.data.recommendation.FlowNeuroEngine
import io.github.aedev.flow.data.recommendation.FlowPersona
import io.github.aedev.flow.player.DeepFlowManager
import io.github.aedev.flow.ui.components.shared.DeepFlowState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsHomeViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val playerPreferences: PlayerPreferences,
    ) : ViewModel() {
        val deepFlow: StateFlow<DeepFlowState> =
            combine(
                playerPreferences.deepFlowActive,
                playerPreferences.deepFlowActivatedAt,
                playerPreferences.deepFlowExpireHours,
                playerPreferences.deepFlowSaveToHistory,
                playerPreferences.deepFlowScrobble,
            ) { active, activatedAt, expireHours, saveToHistory, scrobble ->
                DeepFlowState(active, activatedAt, expireHours, saveToHistory, scrobble)
            }.combine(playerPreferences.deepFlowOnSearch) { state, onSearch ->
                state.copy(showOnSearch = onSearch)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DeepFlowState())

        private val _persona = MutableStateFlow<FlowPersona?>(null)
        val persona: StateFlow<FlowPersona?> = _persona.asStateFlow()

        init {
            refreshPersona()
        }

        /** Re-reads the persona; the engine exposes no stream, so the list refreshes it when shown. */
        fun refreshPersona() {
            viewModelScope.launch {
                _persona.value = runCatching { FlowNeuroEngine.getPersona(FlowNeuroEngine.getBrainSnapshot()) }.getOrNull()
            }
        }

        fun setDeepFlowEnabled(enabled: Boolean) {
            viewModelScope.launch { DeepFlowManager.setEnabled(context, enabled) }
        }

        fun setDeepFlowExpireHours(hours: Int) {
            viewModelScope.launch { playerPreferences.setDeepFlowExpireHours(hours) }
        }

        fun setDeepFlowSaveToHistory(enabled: Boolean) {
            viewModelScope.launch { playerPreferences.setDeepFlowSaveToHistory(enabled) }
        }

        fun setDeepFlowScrobble(enabled: Boolean) {
            viewModelScope.launch { playerPreferences.setDeepFlowScrobble(enabled) }
        }

        fun setDeepFlowOnSearch(enabled: Boolean) {
            viewModelScope.launch { playerPreferences.setDeepFlowOnSearch(enabled) }
        }


        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
