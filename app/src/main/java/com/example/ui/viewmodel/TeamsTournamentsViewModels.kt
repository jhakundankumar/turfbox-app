package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.RosterSerializer
import com.example.data.local.SavedTeamEntity
import com.example.data.model.TournamentSnapshot
import com.example.data.repository.MatchRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TeamsViewModel(
    private val repository: MatchRepository
) : ViewModel() {

    val teams: StateFlow<List<SavedTeamEntity>> = repository.observeSavedTeams()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val profiles: StateFlow<List<PlayerProfileEntity>> = repository.observeAllProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveTeam(id: Long, name: String, captainName: String, players: List<String>) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val cleanPlayers = com.example.data.engine.TeamText.withCaptain(players.map { it.trim() }.filter { it.isNotBlank() })
        val captain = captainName.trim().ifBlank { cleanPlayers.firstOrNull().orEmpty() }
        viewModelScope.launch {
            repository.saveTeam(
                SavedTeamEntity(
                    id = id,
                    name = cleanName,
                    captainName = captain,
                    playersSerialized = RosterSerializer.serialize(cleanPlayers)
                )
            )
        }
    }

    fun deleteTeam(id: Long) {
        viewModelScope.launch {
            repository.deleteTeam(id)
        }
    }

    class Factory(private val repository: MatchRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TeamsViewModel(repository) as T
    }
}

class TournamentsViewModel(
    private val repository: MatchRepository
) : ViewModel() {

    val tournaments: StateFlow<List<TournamentSnapshot>> = repository.observeTournamentSnapshots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedTeams: StateFlow<List<SavedTeamEntity>> = repository.observeSavedTeams()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun createTournament(
        name: String,
        season: String,
        format: String,
        totalOvers: Int,
        playersPerTeam: Int,
        teamNames: List<String>,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = repository.createTournamentWithFixtures(
                name = name,
                season = season,
                format = format,
                totalOvers = totalOvers,
                playersPerTeam = playersPerTeam,
                teamNames = teamNames
            )
            if (id > 0L) onCreated(id)
        }
    }

    fun deleteTournament(id: Long) {
        viewModelScope.launch {
            repository.deleteTournament(id)
        }
    }

    class Factory(private val repository: MatchRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TournamentsViewModel(repository) as T
    }
}

class TournamentDetailViewModel(
    private val tournamentId: Long,
    private val repository: MatchRepository
) : ViewModel() {

    val snapshot: StateFlow<TournamentSnapshot?> = repository.observeTournamentSnapshot(tournamentId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    class Factory(
        private val tournamentId: Long,
        private val repository: MatchRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TournamentDetailViewModel(tournamentId, repository) as T
    }
}

data class StorageUsageSummary(
    val matchCount: Int = 0,
    val ballCount: Int = 0,
    val estimatedKb: Double = 0.0
)

class SettingsViewModel(
    private val repository: MatchRepository
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val storageSummary: StateFlow<StorageUsageSummary> = kotlinx.coroutines.flow.combine(
        repository.observeAllMatchSnapshots(),
        repository.observeAllProfiles(),
        repository.observeSavedTeams()
    ) { matches, profiles, teams ->
        val balls = matches.sumOf { it.allBallsCount }
        val estBytes = (matches.size * 2400L) + (balls * 210L) + (profiles.size * 320L) + (teams.size * 420L)
        StorageUsageSummary(
            matchCount = matches.size,
            ballCount = balls,
            estimatedKb = estBytes / 1024.0
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StorageUsageSummary())

    val deletedMatches: StateFlow<List<com.example.data.model.MatchSnapshot>> =
        repository.observeDeletedMatchSnapshots()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun restoreDeletedMatch(matchId: Long) {
        viewModelScope.launch {
            repository.restoreMatchFromRecycleBin(matchId)
            _statusMessage.value = "Match restored from Recycle Bin."
        }
    }

    fun permanentlyDeleteMatch(matchId: Long) {
        viewModelScope.launch {
            repository.deleteMatch(matchId)
            _statusMessage.value = "Match permanently deleted."
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            repository.emptyRecycleBin()
            _statusMessage.value = "Recycle Bin emptied."
        }
    }

    fun exportJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportAllDataJson()
            onReady(json)
            _statusMessage.value = "Offline backup exported successfully."
        }
    }

    fun cloudBackup(code: String) {
        viewModelScope.launch {
            _statusMessage.value = "Uploading backup…"
            val json = repository.exportAllDataJson()
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.example.data.live.CloudBackup.upload(code, json)
            }
            _statusMessage.value = result.fold(
                onSuccess = { "Backed up to cloud. Your restore code: ${code.uppercase()}" },
                onFailure = { it.message ?: "Cloud backup failed. Check your internet." }
            )
        }
    }

    fun cloudRestore(code: String) {
        viewModelScope.launch {
            _statusMessage.value = "Downloading backup…"
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.example.data.live.CloudBackup.download(code)
            }
            result.fold(
                onSuccess = { importJson(it) },
                onFailure = { _statusMessage.value = it.message ?: "Cloud restore failed. Check your internet." }
            )
        }
    }

    fun importJson(rawJson: String) {
        viewModelScope.launch {
            val result = repository.importAllDataJson(rawJson)
            _statusMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { "Import failed: invalid backup file." }
            )
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _statusMessage.value = "All local TurfBox data has been cleared."
        }
    }

    class Factory(private val repository: MatchRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(repository) as T
    }
}
