package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.MatchSnapshot
import com.example.data.model.TurfRecords
import com.example.data.repository.MatchRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val liveMatches: List<MatchSnapshot> = emptyList(),
    val allMatches: List<MatchSnapshot> = emptyList(),
    val deletedMatches: List<MatchSnapshot> = emptyList(),
    val turfRecords: TurfRecords = TurfRecords(),
    val savedPlayersCount: Int = 0,
    val savedTeamsCount: Int = 0,
    val tournamentsCount: Int = 0,
    val isLoading: Boolean = true
)

class HomeViewModel(
    private val repository: MatchRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            repository.observeAllMatchSnapshots(),
            repository.observeDeletedMatchSnapshots(),
            repository.observeTurfRecords()
        ) { snapshots, deleted, records -> Triple(snapshots, deleted, records) },
        repository.observeAllProfiles(),
        repository.observeSavedTeams(),
        repository.observeTournamentSnapshots()
    ) { (snapshots, deleted, records), profiles, teams, tournaments ->
        HomeUiState(
            liveMatches = snapshots.filter { !it.isMatchOver && it.match.status != "SCHEDULED" },
            allMatches = snapshots,
            deletedMatches = deleted,
            turfRecords = records,
            savedPlayersCount = profiles.size,
            savedTeamsCount = teams.size,
            tournamentsCount = tournaments.size,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun deleteMatch(matchId: Long) {
        viewModelScope.launch {
            repository.moveMatchToRecycleBin(matchId)
        }
    }

    fun restoreDeletedMatch(matchId: Long) {
        viewModelScope.launch {
            repository.restoreMatchFromRecycleBin(matchId)
        }
    }

    fun permanentlyDeleteMatch(matchId: Long) {
        viewModelScope.launch {
            repository.deleteMatch(matchId)
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            repository.emptyRecycleBin()
        }
    }

    fun createRematch(
        matchId: Long,
        tossWinner: String? = null,
        tossDecision: String? = null,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val newId = repository.createRematch(
                sourceMatchId = matchId,
                tossWinner = tossWinner,
                tossDecision = tossDecision
            )
            if (newId != null) {
                onCreated(newId)
            }
        }
    }

    class Factory(private val repository: MatchRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(repository) as T
    }
}
