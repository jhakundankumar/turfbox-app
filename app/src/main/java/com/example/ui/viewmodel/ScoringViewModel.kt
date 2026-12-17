package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlayerProfileEntity
import com.example.data.model.ExtraType
import com.example.data.model.MatchSnapshot
import com.example.data.model.WicketType
import com.example.data.repository.MatchRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ScoringUiState {
    data object Loading : ScoringUiState
    data object NotFound : ScoringUiState
    data class Ready(
        val snapshot: MatchSnapshot,
        val profilesByName: Map<String, PlayerProfileEntity>
    ) : ScoringUiState
}

class ScoringViewModel(
    private val matchId: Long,
    private val repository: MatchRepository
) : ViewModel() {

    val uiState: StateFlow<ScoringUiState> = combine(
        repository.observeMatchSnapshot(matchId),
        repository.observeAllProfiles()
    ) { snapshot, profiles ->
        if (snapshot == null) {
            ScoringUiState.NotFound
        } else {
            ScoringUiState.Ready(
                snapshot = snapshot,
                profilesByName = profiles.associateBy { it.name.trim().lowercase() }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ScoringUiState.Loading
    )

    fun editBall(ballId: Long, runs: Int, extraType: ExtraType) {
        viewModelScope.launch { repository.editBall(matchId, ballId, runs, extraType) }
    }

    fun setShotZone(ballId: Long, zone: Int) {
        viewModelScope.launch { repository.setShotZone(ballId, zone) }
    }

    fun recordRuns(runs: Int) {
        viewModelScope.launch {
            repository.recordDelivery(
                matchId = matchId,
                runsScored = runs,
                extraType = ExtraType.NONE
            )
        }
    }

    fun recordExtra(extraType: ExtraType, additionalRuns: Int) {
        viewModelScope.launch {
            repository.recordDelivery(
                matchId = matchId,
                runsScored = additionalRuns,
                extraType = extraType
            )
        }
    }

    fun recordWicket(
        wicketType: WicketType,
        dismissedBatterName: String,
        fielderName: String,
        runsCompleted: Int,
        extraType: ExtraType,
        nextBatterName: String,
        endInnings: Boolean = false
    ) {
        viewModelScope.launch {
            repository.recordDelivery(
                matchId = matchId,
                runsScored = runsCompleted,
                extraType = extraType,
                isWicket = true,
                wicketType = wicketType,
                dismissedBatterName = dismissedBatterName,
                fielderName = fielderName,
                nextBatterName = nextBatterName,
                endInningsOnWicket = endInnings
            )
        }
    }

    fun advanceOverManually() {
        viewModelScope.launch {
            repository.advanceOverManually(matchId)
        }
    }

    fun toggleMasterOver() {
        viewModelScope.launch {
            repository.toggleMasterOverActive(matchId)
        }
    }

    fun updateMasterOverRules(
        masterOversPerInnings: Int,
        runMultiplier: Int,
        wicketDeduction: Int,
        doubleExtras: Boolean
    ) {
        viewModelScope.launch {
            repository.updateMasterOverRules(
                matchId = matchId,
                masterOversPerInnings = masterOversPerInnings,
                runMultiplier = 2,
                wicketPenalty = -kotlin.math.abs(wicketDeduction),
                doubleExtras = doubleExtras
            )
        }
    }

    fun undoLastBall() {
        viewModelScope.launch {
            repository.undoLastBall(matchId)
        }
    }

    fun swapStrike() {
        viewModelScope.launch {
            repository.swapStrike(matchId)
        }
    }

    fun selectBowler(bowlerName: String) {
        viewModelScope.launch {
            repository.selectBowler(matchId, bowlerName)
        }
    }

    fun changeBatter(
        isStriker: Boolean,
        newBatterName: String,
        replacePreviousBallsInInnings: Boolean
    ) {
        viewModelScope.launch {
            repository.changeBatter(
                matchId = matchId,
                isStriker = isStriker,
                newBatterName = newBatterName,
                replacePreviousBallsInInnings = replacePreviousBallsInInnings
            )
        }
    }

    fun setToss(tossWinner: String, tossDecision: String) {
        viewModelScope.launch { repository.setToss(matchId, tossWinner, tossDecision) }
    }

    fun startFirstInnings(opener1: String, opener2: String, openingBowler: String) {
        viewModelScope.launch {
            repository.startFirstInnings(matchId, opener1, opener2, openingBowler)
        }
    }

    fun startSecondInnings(opener1: String, opener2: String, openingBowler: String) {
        viewModelScope.launch {
            repository.startSecondInnings(matchId, opener1, opener2, openingBowler)
        }
    }

    fun declareInnings() {
        viewModelScope.launch {
            repository.declareCurrentInnings(matchId)
        }
    }

    fun updateTotalOvers(newOvers: Int) {
        viewModelScope.launch {
            repository.updateMatchTotalOvers(matchId, newOvers)
        }
    }

    fun addPlayerToMatch(isTeamA: Boolean, playerName: String, increaseTeamSize: Boolean) {
        viewModelScope.launch {
            repository.addPlayerToMatch(matchId, isTeamA, playerName, increaseTeamSize)
        }
    }

    fun addBatterToCrease(playerName: String) {
        viewModelScope.launch {
            repository.addBatterToCrease(matchId, playerName)
        }
    }

    fun updateCaptains(teamACaptain: String, teamBCaptain: String) {
        viewModelScope.launch {
            repository.updateMatchCaptains(matchId, teamACaptain, teamBCaptain)
        }
    }

    fun moveMatchToRecycleBin(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.moveMatchToRecycleBin(matchId)
            onDeleted()
        }
    }

    fun createRematch(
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

    class Factory(
        private val matchId: Long,
        private val repository: MatchRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ScoringViewModel(matchId, repository) as T
    }
}
