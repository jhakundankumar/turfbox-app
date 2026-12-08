package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlayerProfileEntity
import com.example.data.model.PlayerCareerStats
import com.example.data.repository.MatchRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayersViewModel(
    private val repository: MatchRepository
) : ViewModel() {

    val playerStats: StateFlow<List<PlayerCareerStats>> = repository.observePlayerCareerStats()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun saveProfile(
        id: Long,
        name: String,
        preferredBattingOrder: String,
        battingPosition: Int,
        bowlingStyle: String
    ) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            repository.savePlayerProfile(
                PlayerProfileEntity(
                    id = id,
                    name = trimmed,
                    preferredBattingOrder = preferredBattingOrder,
                    battingPosition = battingPosition.coerceIn(1, 11),
                    bowlingStyle = bowlingStyle
                )
            )
        }
    }

    fun deleteProfile(id: Long) {
        viewModelScope.launch {
            repository.deletePlayerProfile(id)
        }
    }

    class Factory(private val repository: MatchRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = PlayersViewModel(repository) as T
    }
}
